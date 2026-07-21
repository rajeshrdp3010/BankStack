package com.example.order.messaging;

import com.example.order.entity.Order;
import com.example.shared.messaging.PaymentRequestedEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final KafkaTemplate<String, PaymentRequestedEvent> kafkaTemplate;
    private final String paymentRequestsTopic;

    public PaymentEventPublisher(
            KafkaTemplate<String, PaymentRequestedEvent> kafkaTemplate,
            @Value("${app.kafka.topics.payment-requests}") String paymentRequestsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.paymentRequestsTopic = paymentRequestsTopic;
    }

    public void publishPaymentRequested(Order order, String authorizationHeader) {
        PaymentRequestedEvent event = new PaymentRequestedEvent(
                order.getId(),
                order.getSkuCode(),
                order.getQuantity(),
                order.getAmount(),
                authorizationHeader);
        kafkaTemplate.send(paymentRequestsTopic, String.valueOf(order.getId()), event);
        log.info("[PaymentEventPublisher] payment request published - orderId={}, topic={}", order.getId(), paymentRequestsTopic);
    }
}