package com.shop.productcommand.application;

import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsBySku(String sku);

    boolean existsByCategoryId(Long categoryId);

    List<Product> findByIdInAndStatus(List<Long> ids, ProductStatus status);

    List<Product> findByIdInAndStatusNotAndPhotoIdIsNotNull(List<Long> ids, ProductStatus status);

    /** The words that an admin can search for. */
    @Query("select concat(product.name, ' ', product.brand, ' ', product.category.name) from Product product")
    List<String> findAllNames();

    /** Null means: do not use this filter. */
    @Query("""
            select product from Product product
            where product.status = com.shop.productcommand.domain.ProductStatus.PUBLISHED
              and (:category is null or product.category.name = :category)
              and (:text is null or product.name like concat('%', :text, '%'))
            order by product.name
            """)
    List<Product> findPublished(String text, String category, Limit limit);
}
