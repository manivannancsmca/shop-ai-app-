package com.shop.productcommand.application;

import com.shop.productcommand.domain.Review;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What happens when a customer deletes the account. */
@Service
public class CustomerDataService {

    private final ReviewRepository reviewRepository;
    private final ReviewFinder reviewFinder;
    private final VerifiedPurchaseRepository verifiedPurchaseRepository;

    public CustomerDataService(ReviewRepository reviewRepository, ReviewFinder reviewFinder,
                               VerifiedPurchaseRepository verifiedPurchaseRepository) {
        this.reviewRepository = reviewRepository;
        this.reviewFinder = reviewFinder;
        this.verifiedPurchaseRepository = verifiedPurchaseRepository;
    }

    @Transactional
    public void deletePersonalData(String customerId) {
        for (Review review : reviewRepository.findByCustomerId(customerId)) {
            reviewFinder.updateReview(review.getId(), new byte[0]); // no text, so its words leave the search too
            reviewRepository.delete(review);
        }
        verifiedPurchaseRepository.deleteByCustomer(customerId);
    }
}
