package com.example.order.controller;

import com.example.order.client.InventoryClient;
import com.example.order.client.PaymentClient;
import com.example.order.dto.OrderRequest;
import com.example.order.entity.Order;
import com.example.order.security.JwtService;
import com.example.order.service.OrderService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;
    private final JwtService jwtService;
    private final OrderService orderCrudService;

    public OrderController(InventoryClient inventoryClient,
                           PaymentClient paymentClient,
                           JwtService jwtService,
                           OrderService orderCrudService) {
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
        this.jwtService = jwtService;
        this.orderCrudService = orderCrudService;
    }

    @PostMapping("/orders/checkout")
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Map<String, Object> payload,
                                                           @RequestHeader(value = "Authorization", required = false) String authorization) {
        String skuCode = String.valueOf(payload.get("skuCode"));
        Object amount = payload.get("amount");
        log.info("[OrderController] createOrder - skuCode={}, amount={}, authorizationPresent={}",
                skuCode, amount, authorization != null);

        String bearerToken = authorization != null ? authorization : "Bearer " + jwtService.createToken("demo-user");

        Map<String, Object> inventoryResponse = inventoryClient.checkInventory(skuCode, bearerToken);
        log.info("[OrderController] inventoryResponse={}", inventoryResponse);

        Map<String, Object> paymentResponse = paymentClient.pay(bearerToken);
        log.info("[OrderController] paymentResponse={}", paymentResponse);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("orderId", "order-001");
        response.put("status", "PENDING");
        response.put("inventory", inventoryResponse);
        response.put("payment", paymentResponse);
        log.info("[OrderController] createOrder complete - orderId=order-001, status=PENDING");
        return ResponseEntity.accepted().body(response);
    }

    @GetMapping("/orders")
    public ResponseEntity<List<Order>> getAllOrders() {
        log.info("[OrderController] getAllOrders - fetching all orders");
        List<Order> orders = orderCrudService.getAllOrders();
        log.info("[OrderController] getAllOrders - count={}", orders.size());
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<Order> getOrder(@PathVariable Long orderId) {
        log.info("[OrderController] getOrder - orderId={}", orderId);
        Order order = orderCrudService.getOrder(orderId);
        log.info("[OrderController] getOrder - found skuCode={}, status={}, amount={}",
                order.getSkuCode(), order.getStatus(), order.getAmount());
        return ResponseEntity.ok(order);
    }

    @PostMapping("/orders")
    public ResponseEntity<Order> addOrder(@RequestBody OrderRequest request) {
        log.info("[OrderController] addOrder - customerName={}, skuCode={}, quantity={}, amount={}, status={}",
                request.getCustomerName(), request.getSkuCode(), request.getQuantity(), request.getAmount(), request.getStatus());
        Order created = orderCrudService.createOrder(request);
        log.info("[OrderController] addOrder - created orderId={}", created.getId());
        return ResponseEntity.status(201).body(created);
    }

    @PutMapping("/orders/{orderId}")
    public ResponseEntity<Order> updateOrder(@PathVariable Long orderId, @RequestBody OrderRequest request) {
        request.setId(orderId);
        log.info("[OrderController] updateOrder - orderId={}, skuCode={}, quantity={}, amount={}, status={}",
                orderId, request.getSkuCode(), request.getQuantity(), request.getAmount(), request.getStatus());
        Order updated = orderCrudService.updateOrder(request);
        log.info("[OrderController] updateOrder - updated orderId={}", updated.getId());
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/orders/{orderId}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long orderId) {
        log.info("[OrderController] deleteOrder - orderId={}", orderId);
        orderCrudService.deleteOrder(orderId);
        log.info("[OrderController] deleteOrder - deleted orderId={}", orderId);
        return ResponseEntity.noContent().build();
    }
}
