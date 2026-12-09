package com.harshsalunke.ecommerce.service;

import com.harshsalunke.ecommerce.dto.CategoryDtos;
import com.harshsalunke.ecommerce.exception.ApiExceptions;
import com.harshsalunke.ecommerce.model.Category;
import com.harshsalunke.ecommerce.repository.CategoryRepository;
import com.harshsalunke.ecommerce.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository,
                           ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public Page<CategoryDtos.CategoryResponse> list(Pageable pageable) {
        return categoryRepository.findAll(pageable).map(CategoryDtos.CategoryResponse::from);
    }

    @Transactional(readOnly = true)
    public CategoryDtos.CategoryResponse getById(Long id) {
        return CategoryDtos.CategoryResponse.from(findCategory(id));
    }

    @Transactional
    public CategoryDtos.CategoryResponse create(CategoryDtos.CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ApiExceptions.DuplicateResourceException(
                    "A category named '" + name + "' already exists");
        }
        Category category = new Category(name, blankToNull(request.description()));
        return CategoryDtos.CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryDtos.CategoryResponse update(Long id, CategoryDtos.CategoryRequest request) {
        Category category = findCategory(id);
        String name = request.name().trim();
        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiExceptions.DuplicateResourceException(
                            "A category named '" + name + "' already exists");
                });
        category.setName(name);
        category.setDescription(blankToNull(request.description()));
        return CategoryDtos.CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        Category category = findCategory(id);
        if (productRepository.countByCategoryId(id) > 0) {
            throw new ApiExceptions.BadRequestException(
                    "Category still has products. Move or delete them first.");
        }
        categoryRepository.delete(category);
    }

    Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ApiExceptions.ResourceNotFoundException(
                        "Category not found with id " + id));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
