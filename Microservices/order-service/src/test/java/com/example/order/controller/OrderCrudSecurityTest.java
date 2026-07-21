package com.example.order.controller;

import com.example.order.client.InventoryClient;
import com.example.order.config.OrderSecurityConfig;
import com.example.order.entity.Order;
import com.example.order.messaging.PaymentEventPublisher;
import com.example.order.security.JwtService;
import com.example.order.service.OrderService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(OrderSecurityConfig.class)
class OrderSecurityTest {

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

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCanGetOrders() throws Exception {
        when(orderCrudService.getAllOrders())
                .thenReturn(List.of(new Order("Demo User", "100 Main Street", "sku-123", 1L, new BigDecimal("99.99"), "PENDING")));

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCannotCreateOrders() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"A\",\"customerAddress\":\"B\",\"skuCode\":\"sku-123\",\"quantity\":1,\"amount\":99.99}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user", roles = {"ADMIN"})
    void adminRoleCanCreateOrders() throws Exception {
        when(orderCrudService.createOrder(any()))
                .thenReturn(new Order("C", "D", "sku-123", 1L, new BigDecimal("10.00"), "PENDING"));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"C\",\"customerAddress\":\"D\",\"skuCode\":\"sku-123\",\"quantity\":1,\"amount\":10.00}"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = "user", roles = {"ADMIN"})
    void adminRoleCanUpdateOrders() throws Exception {
        when(orderCrudService.updateOrder(any()))
                .thenReturn(new Order("C", "D", "sku-123", 1L, new BigDecimal("10.00"), "CONFIRMED"));

        mockMvc.perform(put("/orders/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"C\",\"customerAddress\":\"D\",\"skuCode\":\"sku-123\",\"quantity\":1,\"amount\":10.00,\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "user", roles = {"ADMIN"})
    void adminRoleCanDeleteOrders() throws Exception {
        mockMvc.perform(delete("/orders/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCanGetOrderById() throws Exception {
        when(orderCrudService.getOrder(1L))
                .thenReturn(new Order("Demo User", "100 Main Street", "sku-123", 1L, new BigDecimal("99.99"), "PENDING"));

        mockMvc.perform(get("/orders/1"))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedCannotGetOrders() throws Exception {
        mockMvc.perform(get("/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void checkoutEndpointIsPublic() throws Exception {
        when(jwtService.createToken("demo-user")).thenReturn("test-token");
        when(inventoryClient.checkInventory(any(), any())).thenReturn(Map.of("available", true));
        when(orderCrudService.createOrder(any()))
                .thenReturn(new Order("Demo User", "100 Main Street", "sku-123", 1L, new BigDecimal("99.99"), "PAYMENT_REQUESTED"));

        mockMvc.perform(post("/orders/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-123\",\"amount\":99.99}"))
                .andExpect(status().isAccepted());
    }

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCannotUpdateOrders() throws Exception {
        mockMvc.perform(put("/orders/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"A\",\"customerAddress\":\"B\",\"skuCode\":\"sku-123\",\"quantity\":1,\"amount\":99.99}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCannotDeleteOrders() throws Exception {
        mockMvc.perform(delete("/orders/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedCannotGetOrderById() throws Exception {
        mockMvc.perform(get("/orders/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedCannotCreateOrder() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"A\",\"customerAddress\":\"B\",\"skuCode\":\"sku-123\",\"quantity\":1,\"amount\":99.99}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedCannotUpdateOrder() throws Exception {
        mockMvc.perform(put("/orders/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"A\",\"customerAddress\":\"B\",\"skuCode\":\"sku-123\",\"quantity\":1,\"amount\":99.99}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedCannotDeleteOrder() throws Exception {
        mockMvc.perform(delete("/orders/1"))
                .andExpect(status().isUnauthorized());
    }
}