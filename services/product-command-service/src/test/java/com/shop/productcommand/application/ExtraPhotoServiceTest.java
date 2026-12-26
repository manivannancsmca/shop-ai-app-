package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Category;
import com.shop.productcommand.domain.ExtraPhoto;
import com.shop.productcommand.domain.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExtraPhotoServiceTest {

    private static final byte[] FILE = {1, 2, 3};

    private final ExtraPhotoRepository extraPhotos = mock(ExtraPhotoRepository.class);
    private final ProductPhotoRepository photos = mock(ProductPhotoRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final PhotoCleaner cleaner = mock(PhotoCleaner.class);
    private final ExtraPhotoService service = new ExtraPhotoService(extraPhotos, photos, products, cleaner);

    private final Product product = new Product("MILK-1", "Milk", "Fresh milk", "Amul", mock(Category.class),
            new BigDecimal("30.00"), Map.of());

    @BeforeEach
    void prepare() {
        when(products.findById(1L)).thenReturn(Optional.of(product));
        when(photos.save(any())).then(returnsFirstArg());
        when(cleaner.clean(FILE)).thenReturn(new byte[]{9});
    }

    @Test
    void theFifthExtraPhotoIsRefused() {
        when(extraPhotos.countByProductId(1L)).thenReturn(3);
        service.add(1L, FILE);
        verify(extraPhotos).save(any());

        when(extraPhotos.countByProductId(1L)).thenReturn(4);
        assertEquals("TOO_MANY_PHOTOS",
                assertThrows(BusinessRuleException.class, () -> service.add(1L, FILE)).getCode());
    }

    @Test
    void customersDoNotSeeThePhotosOfADraft() {
        when(extraPhotos.findByProductIdOrderById(1L)).thenReturn(List.of(new ExtraPhoto(1L, "back-side")));

        assertEquals(List.of("back-side"), service.getPhotoIds(1L));
        assertEquals(List.of(), service.getPublishedPhotoIds(1L));

        product.publish();
        assertEquals(List.of("back-side"), service.getPublishedPhotoIds(1L));
    }

    @Test
    void aRetiredProductKeepsItsPhotos() {
        product.publish();
        product.retire();

        assertThrows(BusinessRuleException.class, () -> service.add(1L, FILE));
        assertThrows(BusinessRuleException.class, () -> service.remove(1L, "back-side"));
    }

    /** Otherwise, a wrong address could delete the main photo, or the photo of another product. */
    @Test
    void onlyAnExtraPhotoOfThisProductIsDeleted() {
        service.remove(1L, "photo-of-another-product");
        verify(photos, never()).deleteById(any());

        when(extraPhotos.findByProductIdAndPhotoId(1L, "back-side"))
                .thenReturn(Optional.of(new ExtraPhoto(1L, "back-side")));
        service.remove(1L, "back-side");
        verify(photos).deleteById("back-side");
    }
}
