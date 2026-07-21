package com.example.order.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class PaymentClientFallbackFactory implements FallbackFactory<PaymentClient> {

    private static final Logger log = LoggerFactory.getLogger(PaymentClientFallbackFactory.class);

    @Override
    public PaymentClient create(Throwable cause) {
        return authorization -> {
            log.warn("[PaymentClientFallback] authorizationPresent={}, cause={}",
                    authorization != null, cause == null ? "payment service unavailable" : cause.getMessage());
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("status", "DEGRADED");
            fallback.put("fallback", true);
            fallback.put("reason", cause == null ? "payment service unavailable" : cause.getMessage());
            fallback.put("authorizationHeader", authorization);
            return fallback;
        };
    }
}