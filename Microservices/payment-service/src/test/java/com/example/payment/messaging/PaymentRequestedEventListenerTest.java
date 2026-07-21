package com.example.payment.messaging;

import com.example.payment.security.JwtValidator;
import com.example.shared.messaging.PaymentRequestedEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PaymentRequestedEventListenerTest {

    @Mock
    private JwtValidator jwtValidator;

    @InjectMocks
    private PaymentRequestedEventListener paymentRequestedEventListener;

    @Test
    void shouldValidateBearerTokenFromKafkaEvent() {
        PaymentRequestedEvent event = new PaymentRequestedEvent(
                42L,
                "sku-123",
                1L,
                new BigDecimal("99.99"),
                "Bearer signed-token");

        paymentRequestedEventListener.handle(event);

        verify(jwtValidator).validate("Bearer signed-token");
    }
}