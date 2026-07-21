package com.example.payment;

import com.example.payment.controller.PaymentController;
import com.example.payment.security.JwtValidator;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@WebMvcTest(PaymentController.class)
@Import(JwtValidator.class)
class PaymentControllerTest {

    private static final String SECRET = "my-very-secret-key-for-demo-only-123456";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldAcceptPaymentWithBearerToken() throws Exception {
        String bearerToken = createBearerToken();

        mockMvc.perform(post("/payments")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void shouldReturnUnauthorizedForMalformedBearerToken() throws Exception {
        mockMvc.perform(post("/payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnUnauthorizedWhenNoAuthorizationHeaderProvided() throws Exception {
        mockMvc.perform(post("/payments"))
                .andExpect(status().isUnauthorized());
    }

    private String createBearerToken() {
        SecretKey secretKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("test-user")
                .claim("role", "USER")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(secretKey)
                .compact();
        return "Bearer " + token;
    }
}
