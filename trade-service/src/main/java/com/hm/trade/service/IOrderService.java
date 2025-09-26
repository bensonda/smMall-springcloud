package com.hm.trade.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hm.api.domain.dto.OrderDetailDTO;
import com.hm.trade.domain.dto.OrderFormDTO;
import com.hm.trade.domain.po.Order;
import com.hm.trade.domain.vo.OrderDetailVo;

import java.util.List;


/**
 * <p>
 *  服务类
 * </p>
 *
 * @author 虎哥
 * @since 2023-05-05
 */
public interface IOrderService extends IService<Order> {

    Long createOrder(OrderFormDTO orderFormDTO);

    void markOrderPaySuccess(Long orderId);

    List<OrderDetailDTO> getItemIdByOrderId(Long orderId);

    List<OrderDetailVo> getOrderLByUserId(Long userId);
}
