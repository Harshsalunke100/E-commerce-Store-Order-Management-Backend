package com.harshsalunke.ecommerce.service;

import com.harshsalunke.ecommerce.dto.CartDtos;
import com.harshsalunke.ecommerce.exception.ApiExceptions;
import com.harshsalunke.ecommerce.model.Cart;
import com.harshsalunke.ecommerce.model.CartItem;
import com.harshsalunke.ecommerce.model.Customer;
import com.harshsalunke.ecommerce.model.Product;
import com.harshsalunke.ecommerce.repository.CartItemRepository;
import com.harshsalunke.ecommerce.repository.CartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shopping cart operations. Adding a product that is already in the cart
 * increases its quantity. Quantities are checked against current stock
 * here for fast feedback, and again (under lock) at checkout.
 */
@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CustomerService customerService;
    private final ProductService productService;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       CustomerService customerService,
                       ProductService productService) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.customerService = customerService;
        this.productService = productService;
    }

    @Transactional
    public CartDtos.CartResponse getCart(Long customerId) {
        return CartDtos.CartResponse.from(getOrCreateCart(customerId));
    }

    @Transactional
    public CartDtos.CartResponse addItem(Long customerId, CartDtos.AddCartItemRequest request) {
        Cart cart = getOrCreateCart(customerId);
        Product product = productService.findProduct(request.productId());
        if (!product.isActive()) {
            throw new ApiExceptions.BadRequestException(
                    "Product '" + product.getName() + "' is not available");
        }

        CartItem item = cartItemRepository
                .findByCartIdAndProductId(cart.getId(), product.getId())
                .orElseGet(() -> {
                    CartItem newItem = new CartItem(cart, product, 0);
                    cart.getItems().add(newItem);
                    return newItem;
                });

        int newQuantity = item.getQuantity() + request.quantity();
        requireStock(product, newQuantity);
        item.setQuantity(newQuantity);
        return CartDtos.CartResponse.from(cartRepository.save(cart));
    }

    @Transactional
    public CartDtos.CartResponse updateItemQuantity(Long customerId, Long itemId, int quantity) {
        CartItem item = findOwnedItem(customerId, itemId);
        requireStock(item.getProduct(), quantity);
        item.setQuantity(quantity);
        return CartDtos.CartResponse.from(cartRepository.save(item.getCart()));
    }

    @Transactional
    public CartDtos.CartResponse removeItem(Long customerId, Long itemId) {
        CartItem item = findOwnedItem(customerId, itemId);
        Cart cart = item.getCart();
        cart.getItems().remove(item);
        return CartDtos.CartResponse.from(cartRepository.save(cart));
    }

    @Transactional
    public CartDtos.CartResponse clearCart(Long customerId) {
        Cart cart = getOrCreateCart(customerId);
        cart.getItems().clear();
        return CartDtos.CartResponse.from(cartRepository.save(cart));
    }

    Cart getOrCreateCart(Long customerId) {
        Customer customer = customerService.findCustomer(customerId);
        return cartRepository.findByCustomerId(customerId)
                .orElseGet(() -> cartRepository.save(new Cart(customer)));
    }

    private CartItem findOwnedItem(Long customerId, Long itemId) {
        customerService.findCustomer(customerId);
        return cartItemRepository.findByIdAndCartCustomerId(itemId, customerId)
                .orElseThrow(() -> new ApiExceptions.ResourceNotFoundException(
                        "Cart item not found with id " + itemId));
    }

    private void requireStock(Product product, int requestedQuantity) {
        if (requestedQuantity > product.getStockQuantity()) {
            throw new ApiExceptions.InsufficientStockException(
                    "Only " + product.getStockQuantity() + " unit(s) of '"
                            + product.getName() + "' are in stock");
        }
    }
}
