package com.shop.productcommand.api;

import com.shop.productcommand.application.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The admin changes the categories, and everybody can read the names of the ones with products for sale. */
@RestController
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/api/categories")
    public List<String> listForCustomers() {
        return categoryService.listForCustomers();
    }

    /** The admin screen shows these categories in a list, so nobody has to know their ids. */
    @GetMapping("/api/admin/categories")
    public List<CategoryResponse> list() {
        return categoryService.listWithCount().stream().map(CategoryResponse::from).toList();
    }

    @PostMapping("/api/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody SaveCategoryRequest request) {
        return CategoryResponse.withoutProducts(categoryService.create(request.name()));
    }

    @PutMapping("/api/admin/categories/{id}")
    public CategoryResponse rename(@PathVariable Long id, @Valid @RequestBody SaveCategoryRequest request) {
        return CategoryResponse.withoutProducts(categoryService.rename(id, request.name()));
    }
}
