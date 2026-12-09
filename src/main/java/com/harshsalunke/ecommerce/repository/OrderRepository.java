package com.harshsalunke.ecommerce.repository;

import com.harshsalunke.ecommerce.model.Order;
import com.harshsalunke.ecommerce.model.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
    List<Order> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
