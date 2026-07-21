package com.example.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Map;

@FeignClient(name = "inventory-service", url = "${inventory.service.url:http://localhost:8082}", fallbackFactory = InventoryClientFallbackFactory.class)
public interface InventoryClient {

    @GetMapping("/inventory/{skuCode}")
    Map<String, Object> checkInventory(@PathVariable("skuCode") String skuCode,
                                       @RequestHeader("Authorization") String authorization);
}
