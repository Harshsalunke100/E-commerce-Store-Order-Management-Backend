package com.harshsalunke.ecommerce.controller;

import com.harshsalunke.ecommerce.dto.ProductDtos;
import com.harshsalunke.ecommerce.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Inventory views and stock adjustments. */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final ProductService productService;

    public InventoryController(ProductService productService) {
        this.productService = productService;
    }

    /** Products at or below the threshold (default 5), lowest stock first. */
    @GetMapping("/low-stock")
    public List<ProductDtos.ProductResponse> lowStock(
            @RequestParam(defaultValue = "5") int threshold) {
        return productService.lowStock(threshold);
    }

    @PatchMapping("/products/{id}/stock")
    public ProductDtos.ProductResponse updateStock(
            @PathVariable Long id,
            @Valid @RequestBody ProductDtos.StockUpdateRequest request) {
        return productService.updateStock(id, request.stockQuantity());
    }
}
