package com.harshsalunke.ecommerce.dto;

import com.harshsalunke.ecommerce.model.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class CategoryDtos {

    private CategoryDtos() {
    }

    public record CategoryRequest(
            @NotBlank(message = "Category name is required")
            @Size(max = 100, message = "Category name must be at most 100 characters")
            String name,

            @Size(max = 500, message = "Description must be at most 500 characters")
            String description
    ) {
    }

    public record CategoryResponse(Long id, String name, String description,
                                   LocalDateTime createdAt, LocalDateTime updatedAt) {
        public static CategoryResponse from(Category category) {
            return new CategoryResponse(category.getId(), category.getName(),
                    category.getDescription(), category.getCreatedAt(), category.getUpdatedAt());
        }
    }
}
