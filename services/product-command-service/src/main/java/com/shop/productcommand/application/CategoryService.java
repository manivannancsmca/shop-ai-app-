package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Category;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Everything an admin can do with a category. */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    public List<CategoryWithCount> listWithCount() {
        return categoryRepository.findAllWithCount();
    }

    public List<String> listForCustomers() {
        return categoryRepository.findNamesForCustomers();
    }

    @Transactional
    public Category create(String name) {
        String cleanName = clean(name);
        checkIsFree(cleanName, null);
        return categoryRepository.save(new Category(cleanName));
    }

    /**
     * Only for a category without products. The search, the coupons and the links know a category by its name,
     * so with a new name, a coupon for this category would not work any more.
     */
    @Transactional
    public Category rename(Long id, String name) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category " + id + " was not found."));
        if (productRepository.existsByCategoryId(id)) {
            throw new BusinessRuleException("CATEGORY_HAS_PRODUCTS",
                    "The category " + category.getName() + " has products, so its name must stay.");
        }
        String cleanName = clean(name);
        checkIsFree(cleanName, id);
        category.rename(cleanName);
        return category;
    }

    /** "bakery" is the same as "Bakery". A category may keep its own name, for example to change only a big letter. */
    private void checkIsFree(String name, Long ownId) {
        categoryRepository.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw new BusinessRuleException("CATEGORY_ALREADY_EXISTS",
                            "The category " + other.getName() + " already exists.");
                });
    }

    /** " Garden   Tools " -> "Garden Tools" */
    private String clean(String name) {
        return name.strip().replaceAll("\\s+", " ");
    }
}
