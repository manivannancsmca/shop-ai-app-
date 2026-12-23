package com.shop.productcommand.application;

import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    Page<Product> findByStatus(ProductStatus status, Pageable pageable);

    List<Product> findByIdInAndStatus(List<Long> ids, ProductStatus status);
}
