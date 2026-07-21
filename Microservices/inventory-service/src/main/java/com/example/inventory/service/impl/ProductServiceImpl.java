package com.example.inventory.service.impl;

import com.example.inventory.dto.ProductRequest;
import com.example.inventory.entity.Product;
import com.example.inventory.repository.ProductRepository;
import com.example.inventory.service.ProductService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductServiceImpl.class);

    private final ProductRepository inventoryProductRepository;

    public ProductServiceImpl(ProductRepository inventoryProductRepository) {
        this.inventoryProductRepository = inventoryProductRepository;
    }

    @Override
    public List<Product> getAllProducts() {
        List<Product> products = inventoryProductRepository.findAll();
        log.info("[InventoryCrudService] getAllProducts - count={}", products.size());
        return products;
    }

    @Override
    public Product getProduct(Long productId) {
        log.info("[InventoryCrudService] getProduct - productId={}", productId);
        return inventoryProductRepository.findById(productId)
                .orElseThrow(() -> {
                    log.warn("[InventoryCrudService] getProduct - not found productId={}", productId);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + productId);
                });
    }

    @Override
    public Product getProductBySkuCode(String skuCode) {
        log.info("[InventoryCrudService] getProductBySkuCode - skuCode={}", skuCode);
        return inventoryProductRepository.findBySkuCode(skuCode)
                .orElseThrow(() -> {
                    log.warn("[InventoryCrudService] getProductBySkuCode - not found skuCode={}", skuCode);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + skuCode);
                });
    }

    @Override
    public Product createProduct(ProductRequest request) {
        log.info("[InventoryCrudService] createProduct - skuCode={}, name={}, description={}, quantity={}",
                request.getSkuCode(), request.getName(), request.getDescription(), request.getQuantity());
        Product product = new Product(request.getSkuCode(), request.getName(), request.getDescription(), request.getQuantity());
        Product saved = inventoryProductRepository.save(product);
        log.info("[InventoryCrudService] createProduct - saved productId={}, skuCode={}", saved.getId(), saved.getSkuCode());
        return saved;
    }

    @Override
    public Product updateProduct(ProductRequest request) {
        log.info("[InventoryCrudService] updateProduct - productId={}, skuCode={}, name={}, quantity={}",
                request.getId(), request.getSkuCode(), request.getName(), request.getQuantity());
        Product product = getProduct(request.getId());
        product.setSkuCode(request.getSkuCode());
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setQuantity(request.getQuantity());
        Product saved = inventoryProductRepository.save(product);
        log.info("[InventoryCrudService] updateProduct - updated productId={}, skuCode={}", saved.getId(), saved.getSkuCode());
        return saved;
    }

    @Override
    public void deleteProduct(Long productId) {
        log.info("[InventoryCrudService] deleteProduct - productId={}", productId);
        inventoryProductRepository.delete(getProduct(productId));
        log.info("[InventoryCrudService] deleteProduct - deleted productId={}", productId);
    }
}