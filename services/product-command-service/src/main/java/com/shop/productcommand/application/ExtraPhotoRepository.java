package com.shop.productcommand.application;

import com.shop.productcommand.domain.ExtraPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExtraPhotoRepository extends JpaRepository<ExtraPhoto, Long> {

    List<ExtraPhoto> findByProductIdOrderById(Long productId);

    Optional<ExtraPhoto> findByProductIdAndPhotoId(Long productId, String photoId);

    int countByProductId(Long productId);
}
