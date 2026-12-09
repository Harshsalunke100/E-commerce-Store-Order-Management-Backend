package com.harshsalunke.ecommerce.controller;

import com.harshsalunke.ecommerce.dto.OrderDtos;
import com.harshsalunke.ecommerce.dto.PageResponse;
import com.harshsalunke.ecommerce.model.OrderStatus;
import com.harshsalunke.ecommerce.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public PageResponse<OrderDtos.OrderResponse> list(
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return PageResponse.from(orderService.list(status, pageable), r -> r);
    }

    @GetMapping("/{id}")
    public OrderDtos.OrderResponse getById(@PathVariable Long id) {
        return orderService.getById(id);
    }

    @GetMapping("/customer/{customerId}")
    public List<OrderDtos.OrderResponse> listByCustomer(@PathVariable Long customerId) {
        return orderService.listByCustomer(customerId);
    }

    /** PENDING -> CONFIRMED -> SHIPPED -> DELIVERED (or CANCELLED via cancel). */
    @PatchMapping("/{id}/status")
    public OrderDtos.OrderResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrderDtos.OrderStatusUpdateRequest request) {
        return orderService.updateStatus(id, request.status());
    }

    /** Cancels the order and restores its units to inventory. */
    @PostMapping("/{id}/cancel")
    public OrderDtos.OrderResponse cancel(@PathVariable Long id) {
        return orderService.cancel(id);
    }
}
