package com.shop.productcommand.application;

import com.shop.productcommand.domain.Product;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * A simple product list from MySQL. product-query-service uses it when Elasticsearch is down,
 * so customers can still look at products and buy them.
 */
@Service
public class PublishedProductService {

    static final int MAX_PRODUCTS = 100; // MySQL should not do the work of a search engine

    private final ProductRepository productRepository;

    public PublishedProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /** Both filters are optional. An empty filter is the same as no filter. */
    @Transactional(readOnly = true)
    public List<Product> find(String text, String category) {
        List<Product> products =
                productRepository.findPublished(emptyToNull(text), emptyToNull(category), Limit.of(MAX_PRODUCTS));
        products.forEach(product -> product.getAttributes().size()); // load them before the transaction ends
        return products;
    }

    @Transactional(readOnly = true)
    public Product get(Long id) {
        Product product = productRepository.findById(id)
                .filter(Product::isPublished)
                .orElseThrow(() -> new NotFoundException("Product " + id + " was not found."));
        product.getAttributes().size();
        return product;
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
