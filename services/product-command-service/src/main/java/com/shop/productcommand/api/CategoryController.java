package com.shop.productcommand.api;

import com.shop.productcommand.application.ProductCommandService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The admin screen shows these categories in a list, so nobody has to know their ids. */
@RestController
public class CategoryController {

    private final ProductCommandService productCommandService;

    public CategoryController(ProductCommandService productCommandService) {
        this.productCommandService = productCommandService;
    }

    @GetMapping("/api/admin/categories")
    public List<CategoryResponse> list() {
        return productCommandService.listCategories().stream().map(CategoryResponse::from).toList();
    }
}
