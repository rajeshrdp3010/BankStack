package com.example.inventory.controller;

import com.example.inventory.dto.ProductRequest;
import com.example.inventory.entity.Product;
import com.example.inventory.security.JwtValidator;
import com.example.inventory.service.ProductService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class InventoryController {

    private static final Logger log = LoggerFactory.getLogger(InventoryController.class);

    private final JwtValidator jwtValidator;
    private final ProductService inventoryCrudService;

    public InventoryController(JwtValidator jwtValidator, ProductService inventoryCrudService) {
        this.jwtValidator = jwtValidator;
        this.inventoryCrudService = inventoryCrudService;
    }

    @GetMapping("/inventory/{skuCode}")
    public ResponseEntity<Map<String, Object>> checkInventory(@PathVariable String skuCode,
                                                              @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.info("[InventoryController] checkInventory - skuCode={}, authorizationPresent={}", skuCode, authorization != null);
        jwtValidator.validate(authorization == null ? "" : authorization);
        Product product = inventoryCrudService.getProductBySkuCode(skuCode);
        boolean available = product.getQuantity() > 0;
        log.info("[InventoryController] checkInventory - skuCode={}, name={}, quantity={}, available={}",
                skuCode, product.getName(), product.getQuantity(), available);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("skuCode", skuCode);
        response.put("available", available);
        response.put("quantity", product.getQuantity());
        response.put("authorizationHeader", authorization);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/products")
    public ResponseEntity<List<Product>> getAllProducts() {
        log.info("[InventoryController] getAllProducts - fetching all products");
        List<Product> products = inventoryCrudService.getAllProducts();
        log.info("[InventoryController] getAllProducts - count={}", products.size());
        return ResponseEntity.ok(products);
    }

    @GetMapping("/products/{productId}")
    public ResponseEntity<Product> getProduct(@PathVariable Long productId) {
        log.info("[InventoryController] getProduct - productId={}", productId);
        Product product = inventoryCrudService.getProduct(productId);
        log.info("[InventoryController] getProduct - found skuCode={}, name={}, quantity={}",
                product.getSkuCode(), product.getName(), product.getQuantity());
        return ResponseEntity.ok(product);
    }

    @PostMapping("/products")
    public ResponseEntity<Product> addProduct(@RequestBody ProductRequest request) {
        log.info("[InventoryController] addProduct - skuCode={}, name={}, description={}, quantity={}",
                request.getSkuCode(), request.getName(), request.getDescription(), request.getQuantity());
        Product created = inventoryCrudService.createProduct(request);
        log.info("[InventoryController] addProduct - created productId={}, skuCode={}", created.getId(), created.getSkuCode());
        return ResponseEntity.status(201).body(created);
    }

    @PutMapping("/products/{productId}")
    public ResponseEntity<Product> updateProduct(@PathVariable Long productId, @RequestBody ProductRequest request) {
        request.setId(productId);
        log.info("[InventoryController] updateProduct - productId={}, skuCode={}, name={}, quantity={}",
                productId, request.getSkuCode(), request.getName(), request.getQuantity());
        Product updated = inventoryCrudService.updateProduct(request);
        log.info("[InventoryController] updateProduct - updated productId={}", updated.getId());
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/products/{productId}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long productId) {
        inventoryCrudService.deleteProduct(productId);
        return ResponseEntity.noContent().build();
    }
}
