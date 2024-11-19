package com.hm.api.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient("pay-service")
public interface PayClient {

    @GetMapping("/pay-orders/{id}")
    public Long OrderIdByPayId(@PathVariable("id") Long id);

}
