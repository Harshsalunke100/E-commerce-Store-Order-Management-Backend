package com.harshsalunke.ecommerce.dto;

import com.harshsalunke.ecommerce.model.Product;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record ProductRequest(
            @NotBlank(message = "SKU is required")
            @Size(max = 64, message = "SKU must be at most 64 characters")
            String sku,

            @NotBlank(message = "Product name is required")
            @Size(max = 180, message = "Product name must be at most 180 characters")
            String name,

            @Size(max = 2000, message = "Description must be at most 2000 characters")
            String description,

            @NotNull(message = "Price is required")
            @DecimalMin(value = "0.01", message = "Price must be greater than zero")
            @Digits(integer = 15, fraction = 2, message = "Price must have at most 2 decimal places")
            BigDecimal price,

            @NotNull(message = "Stock quantity is required")
            @Min(value = 0, message = "Stock quantity cannot be negative")
            Integer stockQuantity,

            @Size(max = 500, message = "Image URL must be at most 500 characters")
            String imageUrl,

            @NotNull(message = "Category id is required")
            Long categoryId
    ) {
    }

    public record StockUpdateRequest(
            @NotNull(message = "Stock quantity is required")
            @Min(value = 0, message = "Stock quantity cannot be negative")
            Integer stockQuantity
    ) {
    }

    public record ProductResponse(
            Long id, String sku, String name, String description, BigDecimal price,
            int stockQuantity, boolean inStock, String imageUrl, boolean active,
            Long categoryId, String categoryName,
            LocalDateTime createdAt, LocalDateTime updatedAt
    ) {
        public static ProductResponse from(Product product) {
            return new ProductResponse(
                    product.getId(), product.getSku(), product.getName(),
                    product.getDescription(), product.getPrice(),
                    product.getStockQuantity(), product.isInStock(),
                    product.getImageUrl(), product.isActive(),
                    product.getCategory().getId(), product.getCategory().getName(),
                    product.getCreatedAt(), product.getUpdatedAt());
        }
    }
}
