package com.harshsalunke.ecommerce.dto;

import com.harshsalunke.ecommerce.model.Cart;
import com.harshsalunke.ecommerce.model.CartItem;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public final class CartDtos {

    private CartDtos() {
    }

    public record AddCartItemRequest(
            @NotNull(message = "Product id is required")
            Long productId,

            @NotNull(message = "Quantity is required")
            @Min(value = 1, message = "Quantity must be at least 1")
            Integer quantity
    ) {
    }

    public record UpdateCartItemRequest(
            @NotNull(message = "Quantity is required")
            @Min(value = 1, message = "Quantity must be at least 1")
            Integer quantity
    ) {
    }

    public record CartItemResponse(Long id, Long productId, String productName,
                                   String sku, BigDecimal unitPrice, int quantity,
                                   BigDecimal subtotal) {
        public static CartItemResponse from(CartItem item) {
            return new CartItemResponse(
                    item.getId(),
                    item.getProduct().getId(),
                    item.getProduct().getName(),
                    item.getProduct().getSku(),
                    item.getProduct().getPrice(),
                    item.getQuantity(),
                    item.getSubtotal());
        }
    }

    public record CartResponse(Long id, Long customerId, List<CartItemResponse> items,
                               int totalItems, BigDecimal totalAmount) {
        public static CartResponse from(Cart cart) {
            List<CartItemResponse> items = cart.getItems().stream()
                    .map(CartItemResponse::from)
                    .toList();
            int totalItems = cart.getItems().stream()
                    .mapToInt(CartItem::getQuantity)
                    .sum();
            return new CartResponse(cart.getId(), cart.getCustomer().getId(),
                    items, totalItems, cart.getTotalAmount());
        }
    }
}
