package com.example.inventory.controller;

import com.example.inventory.config.InventorySecurityConfig;
import com.example.inventory.entity.Product;
import com.example.inventory.security.JwtValidator;
import com.example.inventory.service.ProductService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
@Import({InventorySecurityConfig.class, JwtValidator.class})
class InventorySecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService inventoryCrudService;

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCanGetProducts() throws Exception {
        when(inventoryCrudService.getAllProducts())
                .thenReturn(List.of(new Product(1L, "sku-123", "Television", "Smart TV", 10L)));

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCannotCreateProducts() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-999\",\"name\":\"Laptop\",\"description\":\"Workstation\",\"quantity\":5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user", roles = {"ADMIN"})
    void adminRoleCanCreateProducts() throws Exception {
        when(inventoryCrudService.createProduct(any()))
                .thenReturn(new Product(3L, "sku-999", "Laptop", "Workstation", 5L));

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-999\",\"name\":\"Laptop\",\"description\":\"Workstation\",\"quantity\":5}"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = "user", roles = {"ADMIN"})
    void adminRoleCanUpdateProducts() throws Exception {
        when(inventoryCrudService.updateProduct(any()))
                .thenReturn(new Product(1L, "sku-123", "Television", "4K TV", 20L));

        mockMvc.perform(put("/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-123\",\"name\":\"Television\",\"description\":\"4K TV\",\"quantity\":20}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "user", roles = {"ADMIN"})
    void adminRoleCanDeleteProducts() throws Exception {
        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCanGetProductById() throws Exception {
        when(inventoryCrudService.getProduct(1L))
                .thenReturn(new Product(1L, "sku-123", "Television", "Smart TV", 10L));

        mockMvc.perform(get("/products/1"))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedCannotGetProducts() throws Exception {
        mockMvc.perform(get("/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCannotUpdateProducts() throws Exception {
        mockMvc.perform(put("/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-123\",\"name\":\"TV\",\"description\":\"Smart TV\",\"quantity\":5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "test", roles = {"USER"})
    void userRoleCannotDeleteProducts() throws Exception {
        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedCannotGetProductById() throws Exception {
        mockMvc.perform(get("/products/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedCannotCreateProduct() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-999\",\"name\":\"Laptop\",\"description\":\"Workstation\",\"quantity\":5}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedCannotUpdateProduct() throws Exception {
        mockMvc.perform(put("/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-123\",\"name\":\"TV\",\"description\":\"Smart TV\",\"quantity\":5}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedCannotDeleteProduct() throws Exception {
        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isUnauthorized());
    }
}