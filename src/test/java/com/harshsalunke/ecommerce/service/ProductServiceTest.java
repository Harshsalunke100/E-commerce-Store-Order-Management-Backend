package com.harshsalunke.ecommerce.service;

import com.harshsalunke.ecommerce.dto.ProductDtos;
import com.harshsalunke.ecommerce.model.Category;
import com.harshsalunke.ecommerce.model.Product;
import com.harshsalunke.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryService categoryService;

    @InjectMocks private ProductService productService;

    /** Product listing delegates pagination and sorting to Pageable. */
    @Test
    void listUsesPageablePaginationAndSorting() {
        Category category = new Category("Electronics", null);
        Product product = new Product("PHONE-001", "Smartphone X1", null,
                new BigDecimal("24999.00"), 25, null, category);
        Pageable pageable = PageRequest.of(0, 10, Sort.by("price").ascending());
        when(productRepository.search(isNull(), isNull(), isNull(), isNull(),
                eq(false), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(product), pageable, 1));

        Page<ProductDtos.ProductResponse> page =
                productService.list(null, null, null, null, false, pageable);

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).sku()).isEqualTo("PHONE-001");
        assertThat(page.getTotalElements()).isEqualTo(1);
        verify(productRepository).search(any(), any(), any(), any(), eq(false), eq(pageable));
    }
}
