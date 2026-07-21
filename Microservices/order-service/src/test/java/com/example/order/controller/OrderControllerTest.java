package com.example.order.controller;

import com.example.order.client.InventoryClient;
import com.example.order.entity.Order;
import com.example.order.messaging.PaymentEventPublisher;
import com.example.order.security.JwtService;
import com.example.order.service.OrderService;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class OrderControllerTest {

    private static final String SECRET = "my-very-secret-key-for-demo-only-123456";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private InventoryClient inventoryClient;

    @MockBean
        private PaymentEventPublisher paymentEventPublisher;

    @MockBean
    private OrderService orderCrudService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldCreateOrderAndPropagateBearerToken() throws Exception {
        String bearerToken = createBearerToken();
                Order order = orderRecord(1L, "PAYMENT_REQUESTED");

        when(inventoryClient.checkInventory("sku-123", bearerToken))
            .thenReturn(Map.of("available", true));
                when(orderCrudService.createOrder(any()))
                        .thenReturn(order);

        mockMvc.perform(post("/orders/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("skuCode", "sku-123", "amount", 99.99))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PAYMENT_REQUESTED"))
                .andExpect(jsonPath("$.payment.status").value("PROCESSING"));

        verifyNoInteractions(jwtService);
        verify(paymentEventPublisher).publishPaymentRequested(order, bearerToken);
    }

    @Test
    void shouldCreateOrderWithGeneratedBearerTokenWhenAuthorizationHeaderMissing() throws Exception {
        String token = createToken();
        String bearerToken = "Bearer " + token;
                Order order = orderRecord(2L, "PAYMENT_REQUESTED");

        when(jwtService.createToken("demo-user")).thenReturn(token);
        when(inventoryClient.checkInventory("sku-123", bearerToken))
            .thenReturn(Map.of("available", true));
                when(orderCrudService.createOrder(any()))
                        .thenReturn(order);

        mockMvc.perform(post("/orders/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("skuCode", "sku-123", "amount", 99.99))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PAYMENT_REQUESTED"));

        verify(jwtService).createToken("demo-user");
        verify(paymentEventPublisher).publishPaymentRequested(order, bearerToken);
    }

    @Test
    void shouldGetAllOrders() throws Exception {
        when(orderCrudService.getAllOrders())
                .thenReturn(List.of(new Order("Alice", "1 Main St", "sku-123", 1L, new BigDecimal("99.99"), "PENDING")));

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerName").value("Alice"))
                .andExpect(jsonPath("$[0].skuCode").value("sku-123"));
    }

    @Test
    void shouldGetOrderById() throws Exception {
        when(orderCrudService.getOrder(1L))
                .thenReturn(new Order("Alice", "1 Main St", "sku-123", 1L, new BigDecimal("99.99"), "PENDING"));

        mockMvc.perform(get("/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("Alice"))
                .andExpect(jsonPath("$.skuCode").value("sku-123"));
    }

    @Test
    void shouldCreateOrderRecord() throws Exception {
        when(orderCrudService.createOrder(any()))
                .thenReturn(new Order("Bob", "2 High St", "sku-456", 2L, new BigDecimal("49.99"), "PENDING"));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"Bob\",\"customerAddress\":\"2 High St\",\"skuCode\":\"sku-456\",\"quantity\":2,\"amount\":49.99}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerName").value("Bob"))
                .andExpect(jsonPath("$.skuCode").value("sku-456"));
    }

    @Test
    void shouldUpdateOrder() throws Exception {
        when(orderCrudService.updateOrder(any()))
                .thenReturn(new Order("Alice", "1 Main St", "sku-123", 1L, new BigDecimal("79.99"), "CONFIRMED"));

        mockMvc.perform(put("/orders/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"Alice\",\"customerAddress\":\"1 Main St\",\"skuCode\":\"sku-123\",\"quantity\":1,\"amount\":79.99,\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void shouldDeleteOrder() throws Exception {
        mockMvc.perform(delete("/orders/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturnEmptyListWhenNoOrders() throws Exception {
        when(orderCrudService.getAllOrders()).thenReturn(List.of());

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void shouldReturnNotFoundForNonExistentOrder() throws Exception {
        when(orderCrudService.getOrder(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: 99"));

        mockMvc.perform(get("/orders/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldIncludeInventoryAndPaymentInCheckoutResponse() throws Exception {
        String bearerToken = createBearerToken();
        Order order = orderRecord(3L, "PAYMENT_REQUESTED");

        when(inventoryClient.checkInventory("sku-123", bearerToken))
                .thenReturn(Map.of("skuCode", "sku-123", "available", true, "quantity", 10));
        when(orderCrudService.createOrder(any()))
                .thenReturn(order);

        mockMvc.perform(post("/orders/checkout")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-123\",\"amount\":99.99}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.orderId").value(3))
                .andExpect(jsonPath("$.inventory.available").value(true))
                .andExpect(jsonPath("$.payment.status").value("PROCESSING"))
                .andExpect(jsonPath("$.payment.transport").value("KAFKA"));
    }

    private Order orderRecord(Long id, String status) {
        Order order = new Order("Alice", "1 Main St", "sku-123", 1L, new BigDecimal("99.99"), status);
        order.setId(id);
        return order;
    }

    private String createBearerToken() {
        return "Bearer " + createToken();
    }

    private String createToken() {
        SecretKey secretKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject("test-user")
                .claim("role", "USER")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(secretKey)
                .compact();
    }
}
