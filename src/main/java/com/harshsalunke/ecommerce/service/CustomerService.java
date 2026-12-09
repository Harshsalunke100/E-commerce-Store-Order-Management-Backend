package com.harshsalunke.ecommerce.service;

import com.harshsalunke.ecommerce.dto.CustomerDtos;
import com.harshsalunke.ecommerce.exception.ApiExceptions;
import com.harshsalunke.ecommerce.model.Cart;
import com.harshsalunke.ecommerce.model.Customer;
import com.harshsalunke.ecommerce.repository.CustomerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public Page<CustomerDtos.CustomerResponse> list(Pageable pageable) {
        return customerRepository.findAll(pageable).map(CustomerDtos.CustomerResponse::from);
    }

    @Transactional(readOnly = true)
    public CustomerDtos.CustomerResponse getById(Long id) {
        return CustomerDtos.CustomerResponse.from(findCustomer(id));
    }

    /** Creates the customer together with their (empty) shopping cart. */
    @Transactional
    public CustomerDtos.CustomerResponse create(CustomerDtos.CustomerRequest request) {
        String email = request.email().trim().toLowerCase();
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiExceptions.DuplicateResourceException(
                    "A customer with email '" + email + "' already exists");
        }
        Customer customer = new Customer(
                request.name().trim(), email,
                blankToNull(request.phone()), blankToNull(request.address()));
        customer.setCart(new Cart(customer));
        return CustomerDtos.CustomerResponse.from(customerRepository.save(customer));
    }

    @Transactional
    public CustomerDtos.CustomerResponse update(Long id, CustomerDtos.CustomerRequest request) {
        Customer customer = findCustomer(id);
        String email = request.email().trim().toLowerCase();
        customerRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiExceptions.DuplicateResourceException(
                            "A customer with email '" + email + "' already exists");
                });
        customer.setName(request.name().trim());
        customer.setEmail(email);
        customer.setPhone(blankToNull(request.phone()));
        customer.setAddress(blankToNull(request.address()));
        return CustomerDtos.CustomerResponse.from(customerRepository.save(customer));
    }

    @Transactional
    public void delete(Long id) {
        customerRepository.delete(findCustomer(id));
    }

    Customer findCustomer(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ApiExceptions.ResourceNotFoundException(
                        "Customer not found with id " + id));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
