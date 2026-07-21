package com.example.inventory.service;

import com.example.inventory.dto.ProductRequest;
import com.example.inventory.entity.Product;

import java.util.List;

public interface ProductService {

    List<Product> getAllProducts();

    Product getProduct(Long productId);

    Product getProductBySkuCode(String skuCode);

    Product createProduct(ProductRequest request);

    Product updateProduct(ProductRequest request);

    void deleteProduct(Long productId);
}