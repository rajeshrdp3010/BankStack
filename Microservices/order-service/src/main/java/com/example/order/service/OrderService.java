package com.example.order.service;

import com.example.order.dto.OrderRequest;
import com.example.order.entity.Order;

import java.util.List;

public interface OrderService {

    List<Order> getAllOrders();

    Order getOrder(Long orderId);

    Order createOrder(OrderRequest request);

    Order updateOrder(OrderRequest request);

    void deleteOrder(Long orderId);
}