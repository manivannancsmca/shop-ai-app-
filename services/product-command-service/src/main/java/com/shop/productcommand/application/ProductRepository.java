package com.shop.productcommand.application;

import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsBySku(String sku);

    List<Product> findByIdInAndStatus(List<Long> ids, ProductStatus status);
}
