package com.hm.trade.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hm.api.client.CartClient;
import com.hm.api.client.ItemClient;
import com.hm.api.domain.dto.ItemDTO;
import com.hm.api.domain.dto.OrderDetailDTO;
import com.hm.trade.domain.dto.OrderFormDTO;
import com.hm.trade.domain.po.Order;
import com.hm.trade.domain.po.OrderDetail;
import com.hm.trade.domain.vo.OrderDetailVo;
import com.hm.trade.mapper.OrderMapper;
import com.hm.trade.service.IOrderDetailService;
import com.hm.trade.service.IOrderService;
import com.hmall.common.exception.BadRequestException;
import com.hmall.common.utils.UserContext;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2023-05-05
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements IOrderService {

    private final ItemClient itemClient;
    private final IOrderDetailService detailService;
    private final CartClient cartClient;
    private final RedissonClient redissonClient;
    private final IOrderDetailService iOrderDetailService;


    @Override
    @GlobalTransactional(name = "order")
    public Long createOrder(OrderFormDTO orderFormDTO) {
        // 1.订单数据
        Order order = new Order();
        // 1.1.查询商品
        List<OrderDetailDTO> detailDTOS = orderFormDTO.getDetails();
        // 1.2.获取商品id和数量的Map
        Map<Long, Integer> itemNumMap = detailDTOS.stream()
                .collect(Collectors.toMap(OrderDetailDTO::getItemId, OrderDetailDTO::getNum));
        Set<Long> itemIds = itemNumMap.keySet();

        //扣减redis中数量在pay中执行

        //商品可以用mulitset(无法设置过期时间)/get缓存到redis
//        Set<String> itemSet = new HashSet<>();
//        BeanUtil.copyProperties(itemIds,itemSet);
//
//        List<ItemDTO> items =new ArrayList<>();
//        List<String> itemString = stringRedisTemplate.opsForValue().multiGet(itemSet);

//        if (Objects.nonNull(itemString) && !itemString.isEmpty()){
//            BeanUtil.copyProperties(itemString,items);
//        }else {
        // 1.3.查询商品
        List<ItemDTO> items = itemClient.queryItemByIds(itemIds);
//            for (ItemDTO itemDto:items){
//                String stringId = itemDto.getId().toString();
//                String jsonStr = JSONUtil.toJsonStr(itemDto);
//                stringRedisTemplate.opsForValue().setIfAbsent(stringId,jsonStr,1, TimeUnit.MINUTES);
//            }
//        }


        if (items.size() < itemIds.size()) {
            throw new BadRequestException("商品不存在");
        }
        // 1.4.基于商品价格、购买数量计算商品总价：totalFee
        int total = 0;
        for (ItemDTO item : items) {
            total += item.getPrice() * itemNumMap.get(item.getId());
        }
        order.setTotalFee(total);
        // 1.5.其它属性
        order.setPaymentType(orderFormDTO.getPaymentType());
        order.setUserId(UserContext.getUser());
        order.setStatus(1);
        // 1.6.将Order写入数据库order表中
        save(order);

        // 2.保存订单详情
        List<OrderDetail> details = buildDetails(order.getId(), items, itemNumMap);
        detailService.saveBatch(details);

        // 3.清理购物车商品
        cartClient.deleteCartItemByIds(itemIds);
        RLock lock = redissonClient.getLock("Lock:item:" + detailDTOS.get(0).getItemId());
        boolean b = lock.tryLock();
        // 4.扣减库存
        if(b) {
            try {
                itemClient.deductStock(detailDTOS);

            } catch (Exception e) {
                throw new RuntimeException("库存不足！");
            }finally {
                lock.unlock();
            }
        }
        return order.getId();
    }

    @Override
    public void markOrderPaySuccess(Long orderId) {
        Order order = new Order();
        order.setId(orderId);
        order.setStatus(2);
        order.setPayTime(LocalDateTime.now());
        updateById(order);
    }

    private List<OrderDetail> buildDetails(Long orderId, List<ItemDTO> items, Map<Long, Integer> numMap) {
        List<OrderDetail> details = new ArrayList<>(items.size());
        for (ItemDTO item : items) {
            OrderDetail detail = new OrderDetail();
            detail.setName(item.getName());
            detail.setSpec(item.getSpec());
            detail.setPrice(item.getPrice());
            detail.setNum(numMap.get(item.getId()));
            detail.setItemId(item.getId());
            detail.setImage(item.getImage());
            detail.setOrderId(orderId);
            details.add(detail);
        }
        return details;
    }
    @Override
    public List<OrderDetailDTO> getItemIdByOrderId(Long orderId) {
        //传来的不是订单号，是支付单号，需要使用支付单号查询订单号
        //修改PayListen，现在是订单号

        List<OrderDetail> list = iOrderDetailService.list(new LambdaQueryWrapper<OrderDetail>().eq(OrderDetail::getOrderId, orderId));
        return list.stream()
                .map(orderDetail -> new OrderDetailDTO(orderDetail.getItemId(),orderDetail.getNum()))
                .collect(Collectors.toList());
    }

    @Override
    public List<OrderDetailVo> getOrderLByUserId(Long userId) {
        ArrayList<OrderDetailVo> ans = new ArrayList<>();
        List<Order> olist = list(new LambdaQueryWrapper<Order>().eq(Order::getUserId, userId).orderByDesc(Order::getCreateTime));
        for (Order o:olist){
            List<OrderDetail> orderDetails = iOrderDetailService.list(new LambdaQueryWrapper<OrderDetail>().eq(OrderDetail::getOrderId, o.getId()));
            OrderDetailVo detailVo = new OrderDetailVo();
            detailVo.setOrderId(o.getId());
            detailVo.setStatus(o.getStatus());
            detailVo.setList(orderDetails);
            ans.add(detailVo);
        }
        return ans;
    }
}
