package com.example.inventory.service.impl;

import com.example.inventory.dto.ProductRequest;
import com.example.inventory.entity.Product;
import com.example.inventory.repository.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product sampleProduct;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = new Product(1L, "sku-123", "Television", "Smart TV", 10L);
        sampleRequest = buildRequest(1L, "sku-123", "Television", "Smart TV", 10L);
    }

    private ProductRequest buildRequest(Long id, String skuCode, String name, String description, Long quantity) {
        ProductRequest r = new ProductRequest();
        r.setId(id);
        r.setSkuCode(skuCode);
        r.setName(name);
        r.setDescription(description);
        r.setQuantity(quantity);
        return r;
    }

    @Test
    void getAllProducts_returnsAllProducts() {
        when(productRepository.findAll()).thenReturn(List.of(sampleProduct));

        List<Product> result = productService.getAllProducts();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSkuCode()).isEqualTo("sku-123");
        assertThat(result.get(0).getName()).isEqualTo("Television");
    }

    @Test
    void getAllProducts_returnsEmptyList_whenNoProducts() {
        when(productRepository.findAll()).thenReturn(Collections.emptyList());

        assertThat(productService.getAllProducts()).isEmpty();
    }

    @Test
    void getProduct_returnsProduct_whenFound() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        Product result = productService.getProduct(1L);

        assertThat(result.getName()).isEqualTo("Television");
        assertThat(result.getQuantity()).isEqualTo(10L);
    }

    @Test
    void getProduct_throwsNotFound_whenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProduct(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void getProductBySkuCode_returnsProduct_whenFound() {
        when(productRepository.findBySkuCode("sku-123")).thenReturn(Optional.of(sampleProduct));

        Product result = productService.getProductBySkuCode("sku-123");

        assertThat(result.getName()).isEqualTo("Television");
        assertThat(result.getQuantity()).isEqualTo(10L);
    }

    @Test
    void getProductBySkuCode_throwsNotFound_whenMissing() {
        when(productRepository.findBySkuCode("sku-unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductBySkuCode("sku-unknown"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void createProduct_savesAndReturnsProduct() {
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        Product result = productService.createProduct(sampleRequest);

        assertThat(result.getSkuCode()).isEqualTo("sku-123");
        assertThat(result.getName()).isEqualTo("Television");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void updateProduct_updatesFieldsAndSaves() {
        sampleRequest.setName("Smart TV 4K");
        sampleRequest.setQuantity(15L);
        Product updated = new Product(1L, "sku-123", "Smart TV 4K", "Smart TV", 15L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenReturn(updated);

        Product result = productService.updateProduct(sampleRequest);

        assertThat(result.getName()).isEqualTo("Smart TV 4K");
        assertThat(result.getQuantity()).isEqualTo(15L);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void updateProduct_throwsNotFound_whenMissing() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(sampleRequest))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void deleteProduct_deletesProduct_whenFound() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        productService.deleteProduct(1L);

        verify(productRepository).delete(sampleProduct);
    }

    @Test
    void deleteProduct_throwsNotFound_whenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.deleteProduct(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }
}
