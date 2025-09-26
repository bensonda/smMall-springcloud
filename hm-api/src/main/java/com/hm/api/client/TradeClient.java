package com.hm.api.client;

import com.hm.api.domain.dto.OrderDetailDTO;
import com.hm.api.domain.po.OrderDetail;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient("trade-service")
public interface TradeClient {
    @PutMapping("/orders/{orderId}")
    void markOrderPaySuccess(@PathVariable("orderId") Long orderId);

    @GetMapping("/orders/detail/{id}")
    public List<OrderDetailDTO> orderDetailItemId(@PathVariable("id") Long orderId);

    @GetMapping("/orders/orderdetail/{id}")
    public List<OrderDetail> getOrderDetailL(@PathVariable("id")Long orderId);

    @PutMapping("/orders/change/")
    public Boolean changeOrderStatus(@RequestParam("orderId") Long orderId, @RequestParam("status") Integer status);

    @PostMapping("/orders/orderdetail")
    public boolean updateOrderDetails(@RequestParam("orderId") Long orderId,@RequestParam("itemId") Long itemId,@RequestParam("is") Integer is);
}
