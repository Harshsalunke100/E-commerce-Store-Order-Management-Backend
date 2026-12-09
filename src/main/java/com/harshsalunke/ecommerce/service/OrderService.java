package com.harshsalunke.ecommerce.service;

import com.harshsalunke.ecommerce.dto.OrderDtos;
import com.harshsalunke.ecommerce.exception.ApiExceptions;
import com.harshsalunke.ecommerce.model.Order;
import com.harshsalunke.ecommerce.model.OrderItem;
import com.harshsalunke.ecommerce.model.OrderStatus;
import com.harshsalunke.ecommerce.model.Product;
import com.harshsalunke.ecommerce.repository.OrderRepository;
import com.harshsalunke.ecommerce.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Order queries and lifecycle: status transitions and cancellation. */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerService customerService;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        CustomerService customerService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.customerService = customerService;
    }

    @Transactional(readOnly = true)
    public Page<OrderDtos.OrderResponse> list(OrderStatus status, Pageable pageable) {
        Page<Order> orders = (status == null)
                ? orderRepository.findAll(pageable)
                : orderRepository.findByStatus(status, pageable);
        return orders.map(OrderDtos.OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderDtos.OrderResponse getById(Long id) {
        return OrderDtos.OrderResponse.from(findOrder(id));
    }

    @Transactional(readOnly = true)
    public List<OrderDtos.OrderResponse> listByCustomer(Long customerId) {
        customerService.findCustomer(customerId);
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(OrderDtos.OrderResponse::from)
                .toList();
    }

    /**
     * Moves an order forward through its lifecycle:
     * PENDING -> CONFIRMED -> SHIPPED -> DELIVERED.
     * Cancellation goes through cancel(), which also restores inventory.
     */
    @Transactional
    public OrderDtos.OrderResponse updateStatus(Long id, OrderStatus newStatus) {
        Order order = findOrder(id);
        if (newStatus == OrderStatus.CANCELLED) {
            return cancel(id);
        }
        if (!isValidTransition(order.getStatus(), newStatus)) {
            throw new ApiExceptions.InvalidOrderStateException(
                    "Cannot move order from " + order.getStatus() + " to " + newStatus);
        }
        order.setStatus(newStatus);
        return OrderDtos.OrderResponse.from(orderRepository.save(order));
    }

    /**
     * Cancels a PENDING or CONFIRMED order and returns its units to
     * inventory, atomically in one transaction.
     */
    @Transactional
    public OrderDtos.OrderResponse cancel(Long id) {
        Order order = findOrder(id);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ApiExceptions.InvalidOrderStateException("Order is already cancelled");
        }
        if (order.getStatus() == OrderStatus.SHIPPED
                || order.getStatus() == OrderStatus.DELIVERED) {
            throw new ApiExceptions.InvalidOrderStateException(
                    "A " + order.getStatus() + " order cannot be cancelled");
        }
        for (OrderItem item : order.getItems()) {
            Product product = productRepository.findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new ApiExceptions.ResourceNotFoundException(
                            "Product not found with id " + item.getProduct().getId()));
            product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
            productRepository.save(product);
        }
        order.setStatus(OrderStatus.CANCELLED);
        return OrderDtos.OrderResponse.from(orderRepository.save(order));
    }

    private boolean isValidTransition(OrderStatus from, OrderStatus to) {
        return switch (from) {
            case PENDING -> to == OrderStatus.CONFIRMED;
            case CONFIRMED -> to == OrderStatus.SHIPPED;
            case SHIPPED -> to == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ApiExceptions.ResourceNotFoundException(
                        "Order not found with id " + id));
    }
}
