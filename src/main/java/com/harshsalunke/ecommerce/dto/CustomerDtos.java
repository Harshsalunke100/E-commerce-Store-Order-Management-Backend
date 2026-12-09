package com.harshsalunke.ecommerce.dto;

import com.harshsalunke.ecommerce.model.Customer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record CustomerRequest(
            @NotBlank(message = "Customer name is required")
            @Size(max = 120, message = "Customer name must be at most 120 characters")
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            @Size(max = 160, message = "Email must be at most 160 characters")
            String email,

            @Size(max = 30, message = "Phone must be at most 30 characters")
            String phone,

            @Size(max = 500, message = "Address must be at most 500 characters")
            String address
    ) {
    }

    public record CustomerResponse(Long id, String name, String email, String phone,
                                   String address, LocalDateTime createdAt,
                                   LocalDateTime updatedAt) {
        public static CustomerResponse from(Customer customer) {
            return new CustomerResponse(customer.getId(), customer.getName(),
                    customer.getEmail(), customer.getPhone(), customer.getAddress(),
                    customer.getCreatedAt(), customer.getUpdatedAt());
        }
    }
}
