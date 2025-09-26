package com.hm.trade.controller;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hm.api.domain.dto.OrderDetailDTO;
import com.hm.trade.domain.dto.OrderFormDTO;
import com.hm.trade.domain.po.Order;
import com.hm.trade.domain.po.OrderDetail;
import com.hm.trade.domain.vo.OrderAllVo;
import com.hm.trade.domain.vo.OrderDetailVo;
import com.hm.trade.domain.vo.OrderVO;
import com.hm.trade.domain.vo.Ordermin;
import com.hm.trade.service.IOrderDetailService;
import com.hm.trade.service.IOrderService;
import com.hmall.common.domain.PageDTO;
import com.hmall.common.domain.PageQuery;
import com.hmall.common.utils.BeanUtils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.annotations.Param;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Api(tags = "订单管理接口")
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {
    private final IOrderService orderService;
    private final IOrderDetailService orderDetailService;

    @ApiOperation("根据id查询订单")
    @GetMapping("/{id}")
    public OrderVO queryOrderById(@Param("订单id")@PathVariable("id") Long orderId) {
        return BeanUtils.copyBean(orderService.getById(orderId), OrderVO.class);
    }
    @GetMapping("/page")
    public PageDTO<OrderAllVo> queryOrderByPage(PageQuery query) {
        // 1.分页查询
        Page<Order> result = orderService.page(query.toMpPage("update_time", false));
        PageDTO<OrderAllVo> dto = PageDTO.of(result, OrderAllVo.class);
        for (OrderAllVo orderAllVo : dto.getList()) {
            List<OrderDetail> list = orderDetailService.list(
                    new LambdaQueryWrapper<OrderDetail>().eq(OrderDetail::getOrderId, orderAllVo.getId()));
            orderAllVo.setItems(BeanUtils.copyList(list, Ordermin.class));
        }
        // 2.封装并返回
        return dto;
    }

    @ApiOperation("创建订单")
    @PostMapping
    public Long createOrder(@RequestBody OrderFormDTO orderFormDTO){
        return orderService.createOrder(orderFormDTO);
    }
    @PutMapping("/change/")
    public Boolean changeOrderStatus(@RequestParam("orderId") Long orderId,
                                     @RequestParam("status") Integer status){
        LambdaUpdateWrapper<Order> updateWrapper = new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, status);
        if (status==3){
            updateWrapper.set(Order::getConsignTime, LocalDateTime.now());
        }else if(status==4){
            updateWrapper.set(Order::getEndTime,LocalDateTime.now());
        } else if (status==6) {
            updateWrapper.set(Order::getCommentTime,LocalDateTime.now());
        }
        return orderService.update(updateWrapper);
    }
    @ApiOperation("标记订单已支付")
    @ApiImplicitParam(name = "orderId", value = "订单id", paramType = "path")
    @PutMapping("/{orderId}")
    public void markOrderPaySuccess(@PathVariable("orderId") Long orderId) {
        orderService.markOrderPaySuccess(orderId);
    }

    @GetMapping("/detail/{id}")
    public List<OrderDetailDTO> orderDetailItemId(@PathVariable("id") Long orderId){
        return orderService.getItemIdByOrderId(orderId);
    }
    @GetMapping("/user/{userId}")
    public List<OrderDetailVo> getByUserId(@PathVariable("userId") Long userId){
        return orderService.getOrderLByUserId(userId);
    }

    @GetMapping("/orderdetail/{id}")
    public List<OrderDetail> getOrderDetailL(@PathVariable("id")Long orderId){
        return orderDetailService.list(new LambdaQueryWrapper<OrderDetail>().eq(OrderDetail::getOrderId,orderId));
    }
    @PostMapping("/orderdetail")
    public boolean updateOrderDetails(@RequestParam("orderId") Long orderId,@RequestParam("itemId") Long itemId,
                                      @RequestParam("is") Integer is){
        LambdaUpdateWrapper<OrderDetail> set = new LambdaUpdateWrapper<OrderDetail>()
                .eq(OrderDetail::getOrderId, orderId)
                .eq(OrderDetail::getItemId, itemId)
                .set(OrderDetail::getIsComment, is);
        return orderDetailService.update(set);
    }
    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable("id")Long id){
        return orderService.removeById(id);
    }

}
