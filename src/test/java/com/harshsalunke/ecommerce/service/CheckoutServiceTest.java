package com.harshsalunke.ecommerce.service;

import com.harshsalunke.ecommerce.dto.OrderDtos;
import com.harshsalunke.ecommerce.exception.ApiExceptions;
import com.harshsalunke.ecommerce.model.Cart;
import com.harshsalunke.ecommerce.model.CartItem;
import com.harshsalunke.ecommerce.model.Category;
import com.harshsalunke.ecommerce.model.Customer;
import com.harshsalunke.ecommerce.model.Order;
import com.harshsalunke.ecommerce.model.Product;
import com.harshsalunke.ecommerce.repository.CartRepository;
import com.harshsalunke.ecommerce.repository.OrderRepository;
import com.harshsalunke.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock private CartRepository cartRepository;
    @Mock private ProductRepository productRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private CustomerService customerService;
    @Mock private CartService cartService;

    @InjectMocks private CheckoutService checkoutService;

    private Customer customer;
    private Product product;
    private Cart cart;

    @BeforeEach
    void setUp() throws Exception {
        customer = new Customer("Harsh", "harsh@example.com", null, "Thane");
        setId(customer, 1L);
        Category category = new Category("Electronics", null);
        product = new Product("PHONE-001", "Smartphone X1", null,
                new BigDecimal("1000.00"), 2, null, category);
        setId(product, 10L);
        cart = new Cart(customer);
    }

    private void setId(Object entity, Long id) throws Exception {
        var field = entity.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }

    @Test
    void checkoutDecrementsStockCreatesOrderAndClearsCart() {
        cart.getItems().add(new CartItem(cart, product, 2));
        when(customerService.findCustomer(1L)).thenReturn(customer);
        when(cartService.getOrCreateCart(1L)).thenReturn(cart);
        when(productRepository.findByIdForUpdate(product.getId()))
                .thenReturn(Optional.of(product));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderDtos.OrderResponse response =
                checkoutService.checkout(new OrderDtos.CheckoutRequest(1L, null));

        assertThat(product.getStockQuantity()).isZero();
        assertThat(response.totalAmount()).isEqualByComparingTo("2000.00");
        assertThat(response.items()).hasSize(1);
        assertThat(cart.getItems()).isEmpty();
    }

    /**
     * Overselling guard: asking for more than inventory holds must fail
     * and leave both stock and orders untouched (the surrounding
     * transaction rolls back in production).
     */
    @Test
    void checkoutRejectsQuantityAboveStock() {
        cart.getItems().add(new CartItem(cart, product, 5));
        when(customerService.findCustomer(1L)).thenReturn(customer);
        when(cartService.getOrCreateCart(1L)).thenReturn(cart);
        when(productRepository.findByIdForUpdate(product.getId()))
                .thenReturn(Optional.of(product));

        assertThatThrownBy(() ->
                checkoutService.checkout(new OrderDtos.CheckoutRequest(1L, null)))
                .isInstanceOf(ApiExceptions.InsufficientStockException.class);

        assertThat(product.getStockQuantity()).isEqualTo(2);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void checkoutRejectsEmptyCart() {
        when(customerService.findCustomer(1L)).thenReturn(customer);
        when(cartService.getOrCreateCart(1L)).thenReturn(cart);

        assertThatThrownBy(() ->
                checkoutService.checkout(new OrderDtos.CheckoutRequest(1L, null)))
                .isInstanceOf(ApiExceptions.EmptyCartException.class);

        verify(orderRepository, never()).save(any());
    }
}
