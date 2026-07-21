package com.example.payment.messaging;

import com.example.payment.security.JwtValidator;
import com.example.shared.messaging.PaymentRequestedEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentRequestedEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentRequestedEventListener.class);

    private final JwtValidator jwtValidator;

    public PaymentRequestedEventListener(JwtValidator jwtValidator) {
        this.jwtValidator = jwtValidator;
    }

    @KafkaListener(topics = "${app.kafka.topics.payment-requests}", groupId = "${spring.kafka.consumer.group-id}")
    public void handle(PaymentRequestedEvent event) {
        log.info("[PaymentRequestedEventListener] payment request received - orderId={}, skuCode={}, amount={}",
                event.orderId(), event.skuCode(), event.amount());
        jwtValidator.validate(event.authorizationHeader() == null ? "" : event.authorizationHeader());
        log.info("[PaymentRequestedEventListener] payment approved - orderId={}", event.orderId());
    }
}