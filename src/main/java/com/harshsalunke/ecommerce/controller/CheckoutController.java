package com.harshsalunke.ecommerce.controller;

import com.harshsalunke.ecommerce.dto.OrderDtos;
import com.harshsalunke.ecommerce.service.CheckoutService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Checkout converts the customer's cart into an order inside a single
 * transaction, decrementing inventory under row locks so out-of-stock
 * items can never be oversold.
 */
@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping
    public ResponseEntity<OrderDtos.OrderResponse> checkout(
            @Valid @RequestBody OrderDtos.CheckoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(checkoutService.checkout(request));
    }
}
