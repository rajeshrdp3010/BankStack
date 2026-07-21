package com.example.order.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class InventoryClientFallbackFactory implements FallbackFactory<InventoryClient> {

    private static final Logger log = LoggerFactory.getLogger(InventoryClientFallbackFactory.class);

    @Override
    public InventoryClient create(Throwable cause) {
        return (skuCode, authorization) -> {
            log.warn("[InventoryClientFallback] skuCode={}, cause={}", skuCode,
                    cause == null ? "inventory service unavailable" : cause.getMessage());
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("skuCode", skuCode);
            fallback.put("available", false);
            fallback.put("fallback", true);
            fallback.put("reason", cause == null ? "inventory service unavailable" : cause.getMessage());
            return fallback;
        };
    }
}