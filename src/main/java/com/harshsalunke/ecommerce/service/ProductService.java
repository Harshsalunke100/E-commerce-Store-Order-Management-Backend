package com.harshsalunke.ecommerce.service;

import com.harshsalunke.ecommerce.dto.ProductDtos;
import com.harshsalunke.ecommerce.exception.ApiExceptions;
import com.harshsalunke.ecommerce.model.Category;
import com.harshsalunke.ecommerce.model.Product;
import com.harshsalunke.ecommerce.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Product catalog and inventory management. Listing uses Pageable for
 * pagination and sorting (page, size, sort parameters).
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryService categoryService;

    public ProductService(ProductRepository productRepository,
                          CategoryService categoryService) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public Page<ProductDtos.ProductResponse> list(String keyword, Long categoryId,
                                                  BigDecimal minPrice, BigDecimal maxPrice,
                                                  boolean inStockOnly, Pageable pageable) {
        String normalizedKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return productRepository.search(normalizedKeyword, categoryId, minPrice, maxPrice,
                        inStockOnly, pageable)
                .map(ProductDtos.ProductResponse::from);
    }

    @Transactional(readOnly = true)
    public ProductDtos.ProductResponse getById(Long id) {
        return ProductDtos.ProductResponse.from(findProduct(id));
    }

    @Transactional
    public ProductDtos.ProductResponse create(ProductDtos.ProductRequest request) {
        String sku = request.sku().trim();
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ApiExceptions.DuplicateResourceException(
                    "A product with SKU '" + sku + "' already exists");
        }
        Category category = categoryService.findCategory(request.categoryId());
        Product product = new Product(
                sku,
                request.name().trim(),
                blankToNull(request.description()),
                request.price(),
                request.stockQuantity(),
                blankToNull(request.imageUrl()),
                category);
        return ProductDtos.ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductDtos.ProductResponse update(Long id, ProductDtos.ProductRequest request) {
        Product product = findProduct(id);
        String sku = request.sku().trim();
        productRepository.findBySkuIgnoreCase(sku)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiExceptions.DuplicateResourceException(
                            "A product with SKU '" + sku + "' already exists");
                });
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setDescription(blankToNull(request.description()));
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setImageUrl(blankToNull(request.imageUrl()));
        product.setCategory(categoryService.findCategory(request.categoryId()));
        return ProductDtos.ProductResponse.from(productRepository.save(product));
    }

    /**
     * Soft delete: the product leaves the catalog but past orders keep
     * referencing it, so order history stays intact.
     */
    @Transactional
    public void delete(Long id) {
        Product product = findProduct(id);
        product.setActive(false);
        productRepository.save(product);
    }

    /** Inventory: set the exact stock level for a product. */
    @Transactional
    public ProductDtos.ProductResponse updateStock(Long id, int stockQuantity) {
        Product product = findProduct(id);
        product.setStockQuantity(stockQuantity);
        return ProductDtos.ProductResponse.from(productRepository.save(product));
    }

    /** Inventory: products at or below the given stock threshold. */
    @Transactional(readOnly = true)
    public List<ProductDtos.ProductResponse> lowStock(int threshold) {
        return productRepository.findByStockQuantityLessThanEqualOrderByStockQuantityAsc(threshold)
                .stream()
                .filter(Product::isActive)
                .map(ProductDtos.ProductResponse::from)
                .toList();
    }

    Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ApiExceptions.ResourceNotFoundException(
                        "Product not found with id " + id));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
