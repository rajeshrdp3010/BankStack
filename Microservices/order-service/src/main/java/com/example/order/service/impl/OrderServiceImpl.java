package com.example.order.service.impl;

import com.example.order.dto.OrderRequest;
import com.example.order.entity.Order;
import com.example.order.repository.OrderRepository;
import com.example.order.service.OrderService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final OrderRepository orderRecordRepository;

    public OrderServiceImpl(OrderRepository orderRecordRepository) {
        this.orderRecordRepository = orderRecordRepository;
    }

    @Override
    public List<Order> getAllOrders() {
        List<Order> orders = orderRecordRepository.findAll();
        log.info("[OrderCrudService] getAllOrders - count={}", orders.size());
        return orders;
    }

    @Override
    public Order getOrder(Long orderId) {
        log.info("[OrderCrudService] getOrder - orderId={}", orderId);
        return orderRecordRepository.findById(orderId)
                .orElseThrow(() -> {
                    log.warn("[OrderCrudService] getOrder - not found orderId={}", orderId);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId);
                });
    }

    @Override
    public Order createOrder(OrderRequest request) {
        log.info("[OrderCrudService] createOrder - customerName={}, customerAddress={}, skuCode={}, quantity={}, amount={}",
                request.getCustomerName(), request.getCustomerAddress(), request.getSkuCode(),
                request.getQuantity(), request.getAmount());
        Order orderRecord = new Order(
                request.getCustomerName(),
                request.getCustomerAddress(),
                request.getSkuCode(),
                request.getQuantity(),
                request.getAmount(),
                request.getStatus() == null ? "PENDING" : request.getStatus());
        Order saved = orderRecordRepository.save(orderRecord);
        log.info("[OrderCrudService] createOrder - saved orderId={}, status={}", saved.getId(), saved.getStatus());
        return saved;
    }

    @Override
    public Order updateOrder(OrderRequest request) {
        log.info("[OrderCrudService] updateOrder - orderId={}, skuCode={}, quantity={}, amount={}, status={}",
                request.getId(), request.getSkuCode(), request.getQuantity(), request.getAmount(), request.getStatus());
        Order orderRecord = getOrder(request.getId());
        orderRecord.setCustomerName(request.getCustomerName());
        orderRecord.setCustomerAddress(request.getCustomerAddress());
        orderRecord.setSkuCode(request.getSkuCode());
        orderRecord.setQuantity(request.getQuantity());
        orderRecord.setAmount(request.getAmount());
        orderRecord.setStatus(request.getStatus() == null ? orderRecord.getStatus() : request.getStatus());
        Order saved = orderRecordRepository.save(orderRecord);
        log.info("[OrderCrudService] updateOrder - updated orderId={}, status={}", saved.getId(), saved.getStatus());
        return saved;
    }

    @Override
    public void deleteOrder(Long orderId) {
        log.info("[OrderCrudService] deleteOrder - orderId={}", orderId);
        orderRecordRepository.delete(getOrder(orderId));
        log.info("[OrderCrudService] deleteOrder - deleted orderId={}", orderId);
    }
}