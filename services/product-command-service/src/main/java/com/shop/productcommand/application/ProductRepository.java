package com.shop.productcommand.application;

import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    /** An empty text finds every name. A null status means every status. */
    @Query("""
            select p from Product p
            where (p.name like concat('%', :text, '%') or p.sku like concat('%', :text, '%'))
              and (:status is null or p.status = :status)
            """)
    Page<Product> search(String text, ProductStatus status, Pageable pageable);

    List<Product> findByIdInAndStatus(List<Long> ids, ProductStatus status);
}
