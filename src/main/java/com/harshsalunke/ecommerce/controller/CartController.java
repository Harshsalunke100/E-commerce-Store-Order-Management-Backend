package com.harshsalunke.ecommerce.controller;

import com.harshsalunke.ecommerce.dto.CartDtos;
import com.harshsalunke.ecommerce.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Shopping cart API, scoped per customer: /api/carts/{customerId}/... */
@RestController
@RequestMapping("/api/carts")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/{customerId}")
    public CartDtos.CartResponse getCart(@PathVariable Long customerId) {
        return cartService.getCart(customerId);
    }

    @PostMapping("/{customerId}/items")
    public CartDtos.CartResponse addItem(
            @PathVariable Long customerId,
            @Valid @RequestBody CartDtos.AddCartItemRequest request) {
        return cartService.addItem(customerId, request);
    }

    @PutMapping("/{customerId}/items/{itemId}")
    public CartDtos.CartResponse updateItemQuantity(
            @PathVariable Long customerId,
            @PathVariable Long itemId,
            @Valid @RequestBody CartDtos.UpdateCartItemRequest request) {
        return cartService.updateItemQuantity(customerId, itemId, request.quantity());
    }

    @DeleteMapping("/{customerId}/items/{itemId}")
    public CartDtos.CartResponse removeItem(@PathVariable Long customerId,
                                            @PathVariable Long itemId) {
        return cartService.removeItem(customerId, itemId);
    }

    @DeleteMapping("/{customerId}")
    public CartDtos.CartResponse clearCart(@PathVariable Long customerId) {
        return cartService.clearCart(customerId);
    }
}
