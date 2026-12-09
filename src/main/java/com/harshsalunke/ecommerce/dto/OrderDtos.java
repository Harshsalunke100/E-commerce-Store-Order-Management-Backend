package com.harshsalunke.ecommerce.dto;

import com.harshsalunke.ecommerce.model.Order;
import com.harshsalunke.ecommerce.model.OrderItem;
import com.harshsalunke.ecommerce.model.OrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record CheckoutRequest(
            @NotNull(message = "Customer id is required")
            Long customerId,

            @Size(max = 500, message = "Shipping address must be at most 500 characters")
            String shippingAddress
    ) {
    }

    public record OrderStatusUpdateRequest(
            @NotNull(message = "Status is required")
            OrderStatus status
    ) {
    }

    public record OrderItemResponse(Long id, Long productId, String productName,
                                    String sku, int quantity, BigDecimal unitPrice,
                                    BigDecimal subtotal) {
        public static OrderItemResponse from(OrderItem item) {
            return new OrderItemResponse(
                    item.getId(),
                    item.getProduct().getId(),
                    item.getProduct().getName(),
                    item.getProduct().getSku(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getSubtotal());
        }
    }

    public record OrderResponse(
            Long id, Long customerId, String customerName, OrderStatus status,
            List<OrderItemResponse> items, BigDecimal totalAmount,
            String shippingAddress, LocalDateTime createdAt, LocalDateTime updatedAt
    ) {
        public static OrderResponse from(Order order) {
            return new OrderResponse(
                    order.getId(),
                    order.getCustomer().getId(),
                    order.getCustomer().getName(),
                    order.getStatus(),
                    order.getItems().stream().map(OrderItemResponse::from).toList(),
                    order.getTotalAmount(),
                    order.getShippingAddress(),
                    order.getCreatedAt(),
                    order.getUpdatedAt());
        }
    }
}
