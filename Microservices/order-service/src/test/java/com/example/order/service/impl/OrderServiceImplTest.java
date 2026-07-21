package com.example.order.service.impl;

import com.example.order.dto.OrderRequest;
import com.example.order.entity.Order;
import com.example.order.repository.OrderRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Order sampleOrder;
    private OrderRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleOrder = new Order("Alice", "1 Main St", "sku-123", 1L, new BigDecimal("99.99"), "PENDING");
        sampleRequest = buildRequest(1L, "Alice", "1 Main St", "sku-123", 1L, new BigDecimal("99.99"), "PENDING");
    }

    private OrderRequest buildRequest(Long id, String customerName, String customerAddress,
                                      String skuCode, Long quantity, BigDecimal amount, String status) {
        OrderRequest r = new OrderRequest();
        r.setId(id);
        r.setCustomerName(customerName);
        r.setCustomerAddress(customerAddress);
        r.setSkuCode(skuCode);
        r.setQuantity(quantity);
        r.setAmount(amount);
        r.setStatus(status);
        return r;
    }

    @Test
    void getAllOrders_returnsAllOrders() {
        when(orderRepository.findAll()).thenReturn(List.of(sampleOrder));

        List<Order> result = orderService.getAllOrders();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCustomerName()).isEqualTo("Alice");
        assertThat(result.get(0).getSkuCode()).isEqualTo("sku-123");
    }

    @Test
    void getAllOrders_returnsEmptyList_whenNoOrders() {
        when(orderRepository.findAll()).thenReturn(Collections.emptyList());

        assertThat(orderService.getAllOrders()).isEmpty();
    }

    @Test
    void getOrder_returnsOrder_whenFound() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        Order result = orderService.getOrder(1L);

        assertThat(result.getSkuCode()).isEqualTo("sku-123");
        assertThat(result.getStatus()).isEqualTo("PENDING");
    }

    @Test
    void getOrder_throwsNotFound_whenMissing() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrder(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void createOrder_savesAndReturnsOrder() {
        when(orderRepository.save(any(Order.class))).thenReturn(sampleOrder);

        Order result = orderService.createOrder(sampleRequest);

        assertThat(result.getCustomerName()).isEqualTo("Alice");
        assertThat(result.getStatus()).isEqualTo("PENDING");
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void createOrder_defaultsToPending_whenStatusIsNull() {
        sampleRequest.setStatus(null);
        when(orderRepository.save(any(Order.class))).thenReturn(sampleOrder);

        orderService.createOrder(sampleRequest);

        verify(orderRepository).save(argThat(order -> "PENDING".equals(order.getStatus())));
    }

    @Test
    void updateOrder_updatesFieldsAndSaves() {
        sampleRequest.setStatus("CONFIRMED");
        Order updated = new Order("Alice", "1 Main St", "sku-123", 1L, new BigDecimal("99.99"), "CONFIRMED");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(updated);

        Order result = orderService.updateOrder(sampleRequest);

        assertThat(result.getStatus()).isEqualTo("CONFIRMED");
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void updateOrder_keepsExistingStatus_whenRequestStatusIsNull() {
        sampleRequest.setStatus(null);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(sampleOrder);

        orderService.updateOrder(sampleRequest);

        verify(orderRepository).save(argThat(order -> "PENDING".equals(order.getStatus())));
    }

    @Test
    void updateOrder_throwsNotFound_whenMissing() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.updateOrder(sampleRequest))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void deleteOrder_deletesOrder_whenFound() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(sampleOrder));

        orderService.deleteOrder(1L);

        verify(orderRepository).delete(sampleOrder);
    }

    @Test
    void deleteOrder_throwsNotFound_whenMissing() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.deleteOrder(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }
}
