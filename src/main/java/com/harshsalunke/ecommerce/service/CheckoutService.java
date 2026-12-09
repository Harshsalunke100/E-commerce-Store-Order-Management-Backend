package com.harshsalunke.ecommerce.service;

import com.harshsalunke.ecommerce.dto.OrderDtos;
import com.harshsalunke.ecommerce.exception.ApiExceptions;
import com.harshsalunke.ecommerce.model.Cart;
import com.harshsalunke.ecommerce.model.CartItem;
import com.harshsalunke.ecommerce.model.Customer;
import com.harshsalunke.ecommerce.model.Order;
import com.harshsalunke.ecommerce.model.OrderItem;
import com.harshsalunke.ecommerce.model.Product;
import com.harshsalunke.ecommerce.repository.CartRepository;
import com.harshsalunke.ecommerce.repository.OrderRepository;
import com.harshsalunke.ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Transactional checkout.
 *
 * The whole flow runs in one database transaction:
 *   1. load the customer's cart (empty cart -> error, nothing changes)
 *   2. lock every product row with SELECT ... FOR UPDATE, in product-id
 *      order so concurrent checkouts cannot deadlock each other
 *   3. verify stock for every line - if any line cannot be fulfilled,
 *      InsufficientStockException rolls the entire transaction back,
 *      so no partial order and no partial stock decrement can happen
 *   4. decrement inventory, snapshot prices into order items, save the
 *      order and clear the cart, all atomically
 *
 * Because the stock check happens while holding the row locks, two
 * customers racing for the last unit cannot both succeed: the second
 * checkout waits, then sees the updated stock and is rejected. That is
 * what prevents overselling out-of-stock items.
 */
@Service
public class CheckoutService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final CustomerService customerService;
    private final CartService cartService;

    public CheckoutService(CartRepository cartRepository,
                           ProductRepository productRepository,
                           OrderRepository orderRepository,
                           CustomerService customerService,
                           CartService cartService) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.customerService = customerService;
        this.cartService = cartService;
    }

    @Transactional
    public OrderDtos.OrderResponse checkout(OrderDtos.CheckoutRequest request) {
        Customer customer = customerService.findCustomer(request.customerId());
        Cart cart = cartService.getOrCreateCart(customer.getId());

        if (cart.getItems().isEmpty()) {
            throw new ApiExceptions.EmptyCartException(
                    "Cannot checkout: the cart is empty");
        }

        // Lock rows in a consistent (product id) order to avoid deadlocks.
        List<CartItem> lines = cart.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();

        String shippingAddress = (request.shippingAddress() == null
                || request.shippingAddress().isBlank())
                ? customer.getAddress()
                : request.shippingAddress().trim();
        Order order = new Order(customer, shippingAddress);

        for (CartItem line : lines) {
            Product product = productRepository.findByIdForUpdate(line.getProduct().getId())
                    .orElseThrow(() -> new ApiExceptions.ResourceNotFoundException(
                            "Product not found with id " + line.getProduct().getId()));

            if (!product.isActive()) {
                throw new ApiExceptions.BadRequestException(
                        "Product '" + product.getName() + "' is no longer available");
            }
            if (line.getQuantity() > product.getStockQuantity()) {
                throw new ApiExceptions.InsufficientStockException(
                        "Insufficient stock for '" + product.getName() + "': requested "
                                + line.getQuantity() + ", available "
                                + product.getStockQuantity());
            }

            product.setStockQuantity(product.getStockQuantity() - line.getQuantity());
            productRepository.save(product);
            order.addItem(new OrderItem(order, product, line.getQuantity(), product.getPrice()));
        }

        Order savedOrder = orderRepository.save(order);
        cart.getItems().clear();
        cartRepository.save(cart);
        return OrderDtos.OrderResponse.from(savedOrder);
    }
}
