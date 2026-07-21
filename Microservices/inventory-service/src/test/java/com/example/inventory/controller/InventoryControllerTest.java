package com.example.inventory.controller;

import com.example.inventory.entity.Product;
import com.example.inventory.security.JwtValidator;
import com.example.inventory.service.ProductService;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@WebMvcTest(InventoryController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(JwtValidator.class)
class InventoryControllerTest {

    private static final String SECRET = "my-very-secret-key-for-demo-only-123456";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService inventoryCrudService;

    @Test
    void shouldReturnInventoryStatusForBearerToken() throws Exception {
        String bearerToken = createBearerToken();

        when(inventoryCrudService.getProductBySkuCode("sku-123"))
                .thenReturn(new Product(1L, "sku-123", "Television", "Smart TV", 10L));

        mockMvc.perform(get("/inventory/sku-123")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void shouldReturnUnauthorizedForMalformedBearerToken() throws Exception {
        mockMvc.perform(get("/inventory/sku-123")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnUnavailableWhenProductOutOfStock() throws Exception {
        String bearerToken = createBearerToken();

        when(inventoryCrudService.getProductBySkuCode("sku-out"))
                .thenReturn(new Product(2L, "sku-out", "Laptop", "Out of Stock", 0L));

        mockMvc.perform(get("/inventory/sku-out")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.quantity").value(0));
    }

    @Test
    void shouldGetAllProducts() throws Exception {
        when(inventoryCrudService.getAllProducts())
                .thenReturn(List.of(new Product(1L, "sku-123", "Television", "Smart TV", 10L)));

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].skuCode").value("sku-123"))
                .andExpect(jsonPath("$[0].name").value("Television"));
    }

    @Test
    void shouldGetProductById() throws Exception {
        when(inventoryCrudService.getProduct(1L))
                .thenReturn(new Product(1L, "sku-123", "Television", "Smart TV", 10L));

        mockMvc.perform(get("/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skuCode").value("sku-123"))
                .andExpect(jsonPath("$.name").value("Television"));
    }

    @Test
    void shouldCreateProduct() throws Exception {
        when(inventoryCrudService.createProduct(any()))
                .thenReturn(new Product(3L, "sku-999", "Laptop", "Developer Laptop", 5L));

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-999\",\"name\":\"Laptop\",\"description\":\"Developer Laptop\",\"quantity\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skuCode").value("sku-999"))
                .andExpect(jsonPath("$.name").value("Laptop"));
    }

    @Test
    void shouldUpdateProduct() throws Exception {
        when(inventoryCrudService.updateProduct(any()))
                .thenReturn(new Product(1L, "sku-123", "Television", "4K Smart TV", 15L));

        mockMvc.perform(put("/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"sku-123\",\"name\":\"Television\",\"description\":\"4K Smart TV\",\"quantity\":15}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("4K Smart TV"))
                .andExpect(jsonPath("$.quantity").value(15));
    }

    @Test
    void shouldDeleteProduct() throws Exception {
        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturnEmptyListWhenNoProducts() throws Exception {
        when(inventoryCrudService.getAllProducts()).thenReturn(List.of());

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void shouldReturnNotFoundForNonExistentProduct() throws Exception {
        when(inventoryCrudService.getProduct(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: 99"));

        mockMvc.perform(get("/products/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundForNonExistentSkuCode() throws Exception {
        String bearerToken = createBearerToken();

        when(inventoryCrudService.getProductBySkuCode("sku-unknown"))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: sku-unknown"));

        mockMvc.perform(get("/inventory/sku-unknown")
                        .header(org.springframework.http.HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound());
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
