package com.shop.productcommand.application;

import com.shop.productcommand.domain.ExtraPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExtraPhotoRepository extends JpaRepository<ExtraPhoto, Long> {

    List<ExtraPhoto> findByProductIdOrderByPositionAscIdAsc(Long productId);

    Optional<ExtraPhoto> findByProductIdAndPhotoId(Long productId, String photoId);
}
