package com.shop.productcommand.application;

import com.shop.productcommand.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByNameIgnoreCase(String name);

    /** "left join": a category without products is in the list too, with 0. */
    @Query("""
            select new com.shop.productcommand.application.CategoryWithCount(category.id, category.name, count(product))
            from Category category left join Product product on product.category = category
            group by category.id, category.name
            order by category.name
            """)
    List<CategoryWithCount> findAllWithCount();

    /** The categories that customers can see: with at least one product that is for sale. */
    @Query("""
            select distinct product.category.name from Product product
            where product.status = com.shop.productcommand.domain.ProductStatus.PUBLISHED
            order by product.category.name
            """)
    List<String> findNamesForCustomers();
}
