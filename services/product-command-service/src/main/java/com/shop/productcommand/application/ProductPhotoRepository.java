package com.shop.productcommand.application;

import com.shop.productcommand.domain.ProductPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductPhotoRepository extends JpaRepository<ProductPhoto, String> {
}
