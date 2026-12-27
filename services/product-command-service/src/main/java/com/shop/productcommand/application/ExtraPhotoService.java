package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.ExtraPhoto;
import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductPhoto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * More photos for the product page. The search and the cart show only the main photo,
 * so nobody else must know about these, and there is no event.
 */
@Service
public class ExtraPhotoService {

    static final int MAX_PHOTOS = 4; // with the main photo, a product has 5

    private final ExtraPhotoRepository extraPhotoRepository;
    private final ProductPhotoRepository photoRepository;
    private final ProductRepository productRepository;
    private final PhotoCleaner photoCleaner;

    public ExtraPhotoService(ExtraPhotoRepository extraPhotoRepository, ProductPhotoRepository photoRepository,
                             ProductRepository productRepository, PhotoCleaner photoCleaner) {
        this.extraPhotoRepository = extraPhotoRepository;
        this.photoRepository = photoRepository;
        this.productRepository = productRepository;
        this.photoCleaner = photoCleaner;
    }

    /** For the admin: also the photos of a draft. */
    @Transactional(readOnly = true)
    public List<String> getPhotoIds(Long productId) {
        findProduct(productId);
        return extraPhotoRepository.findByProductIdOrderByPositionAscIdAsc(productId).stream().map(ExtraPhoto::getPhotoId).toList();
    }

    /** For customers. Empty if the product is not for sale. */
    @Transactional(readOnly = true)
    public List<String> getPublishedPhotoIds(Long productId) {
        boolean isForSale = productRepository.findById(productId).filter(Product::isPublished).isPresent();
        return isForSale ? getPhotoIds(productId) : List.of();
    }

    /** No version here, as for "Goes well with": a new photo does not overwrite the work of another admin. */
    @Transactional
    public String add(Long productId, byte[] file) {
        findProduct(productId).checkNotRetired();
        List<ExtraPhoto> extraPhotos = extraPhotoRepository.findByProductIdOrderByPositionAscIdAsc(productId);
        if (extraPhotos.size() >= MAX_PHOTOS) {
            throw new BusinessRuleException("TOO_MANY_PHOTOS",
                    "This product already has " + MAX_PHOTOS + " more photos. Remove one first.");
        }
        ProductPhoto photo = photoRepository.save(new ProductPhoto(photoCleaner.clean(file)));
        int position = extraPhotos.isEmpty() ? 0 : extraPhotos.getLast().getPosition() + 1; // the new one is the last
        extraPhotoRepository.save(new ExtraPhoto(productId, photo.getId(), position));
        return photo.getId();
    }

    /**
     * The list must have the same photos as the database. If another admin just added or removed one,
     * this admin did not see it yet, so we change nothing.
     */
    @Transactional
    public void changeOrder(Long productId, List<String> photoIds) {
        findProduct(productId).checkNotRetired();
        List<ExtraPhoto> extraPhotos = extraPhotoRepository.findByProductIdOrderByPositionAscIdAsc(productId);
        List<String> currentIds = extraPhotos.stream().map(ExtraPhoto::getPhotoId).toList();
        if (photoIds.size() != currentIds.size() || !Set.copyOf(photoIds).equals(Set.copyOf(currentIds))) {
            throw new BusinessRuleException("PHOTOS_CHANGED",
                    "The photos of this product just changed. Look at them and try again.");
        }
        extraPhotos.forEach(extraPhoto -> extraPhoto.setPosition(photoIds.indexOf(extraPhoto.getPhotoId())));
    }

    /** Nothing happens if the photo is already gone, so two clicks are not a problem. */
    @Transactional
    public void remove(Long productId, String photoId) {
        findProduct(productId).checkNotRetired();
        extraPhotoRepository.findByProductIdAndPhotoId(productId, photoId).ifPresent(extraPhoto -> {
            extraPhotoRepository.delete(extraPhoto);
            photoRepository.deleteById(photoId);
        });
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product " + productId + " was not found."));
    }
}
