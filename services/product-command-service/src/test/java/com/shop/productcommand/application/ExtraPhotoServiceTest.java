package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Category;
import com.shop.productcommand.domain.ExtraPhoto;
import com.shop.productcommand.domain.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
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
        prepareExtraPhotos("a", "b", "c");
        service.add(1L, FILE);
        verify(extraPhotos).save(argThat(extraPhoto -> extraPhoto.getPosition() == 3)); // after a, b and c

        prepareExtraPhotos("a", "b", "c", "d");
        assertEquals("TOO_MANY_PHOTOS",
                assertThrows(BusinessRuleException.class, () -> service.add(1L, FILE)).getCode());
    }

    @Test
    void customersDoNotSeeThePhotosOfADraft() {
        prepareExtraPhotos("back-side");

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
        assertThrows(BusinessRuleException.class, () -> service.changeOrder(1L, List.of()));
    }

    /** Otherwise, a wrong address could delete the main photo, or the photo of another product. */
    @Test
    void onlyAnExtraPhotoOfThisProductIsDeleted() {
        service.remove(1L, "photo-of-another-product");
        verify(photos, never()).deleteById(any());

        when(extraPhotos.findByProductIdAndPhotoId(1L, "back-side"))
                .thenReturn(Optional.of(new ExtraPhoto(1L, "back-side", 0)));
        service.remove(1L, "back-side");
        verify(photos).deleteById("back-side");
    }

    @Test
    void theAdminChangesTheOrder() {
        List<ExtraPhoto> saved = prepareExtraPhotos("a", "b", "c");

        service.changeOrder(1L, List.of("c", "a", "b"));

        assertEquals(List.of(1, 2, 0), saved.stream().map(ExtraPhoto::getPosition).toList());
    }

    @Test
    void theOrderNeedsExactlyThePhotosOfTheProduct() {
        List<ExtraPhoto> saved = prepareExtraPhotos("a", "b");

        for (List<String> wrong : List.of(List.of("b"), List.of("b", "a", "new"), List.of("b", "x"), List.of("b", "b"))) {
            assertEquals("PHOTOS_CHANGED",
                    assertThrows(BusinessRuleException.class, () -> service.changeOrder(1L, wrong)).getCode());
        }
        assertEquals(List.of(0, 1), saved.stream().map(ExtraPhoto::getPosition).toList());
    }

    private List<ExtraPhoto> prepareExtraPhotos(String... photoIds) {
        List<ExtraPhoto> saved = new ArrayList<>();
        for (String photoId : photoIds) {
            saved.add(new ExtraPhoto(1L, photoId, saved.size()));
        }
        when(extraPhotos.findByProductIdOrderByPositionAscIdAsc(1L)).thenReturn(saved);
        return saved;
    }
}
