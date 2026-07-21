package com.example.payment.controller;

import com.example.payment.security.JwtValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final JwtValidator jwtValidator;

    public PaymentController(JwtValidator jwtValidator) {
        this.jwtValidator = jwtValidator;
    }

    @PostMapping("/payments")
    public ResponseEntity<Map<String, Object>> pay(@RequestHeader(value = "Authorization", required = false) String authorization) {
        log.info("[PaymentController] pay - authorizationPresent={}", authorization != null);
        jwtValidator.validate(authorization == null ? "" : authorization);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "APPROVED");
        response.put("authorizationHeader", authorization);
        log.info("[PaymentController] pay - status=APPROVED");
        return ResponseEntity.ok(response);
    }
}
