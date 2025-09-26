package com.hm.api.client;


import com.hm.api.client.fallback.ItemClientFallbackFactory;
import com.hm.api.domain.dto.ItemDTO;
import com.hm.api.domain.dto.OrderDetailDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;

@FeignClient(value = "item-service",fallbackFactory = ItemClientFallbackFactory.class)
public interface ItemClient {

    @GetMapping("/items")
    List<ItemDTO> queryItemByIds(@RequestParam("ids") Collection<Long> ids);
    @PutMapping("/items/stock/deduct")
    public void deductStock(@RequestBody List<OrderDetailDTO> items);
    @PutMapping("/items/stock/return")
    public void reStock(@RequestParam Long id);
    @GetMapping("/items/{id}")
    public ItemDTO queryItemById(@PathVariable("id") Long id);
}
