package com.example.shared.messaging;

import java.math.BigDecimal;

public record PaymentRequestedEvent(
        Long orderId,
        String skuCode,
        Long quantity,
        BigDecimal amount,
        String authorizationHeader) {
}