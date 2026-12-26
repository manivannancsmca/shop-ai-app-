package com.shop.productcommand.api;

import java.util.List;

/** hasMore: there are more reviews than the total, because a search stops at 1000. */
public record AdminReviewPageResponse(List<AdminReviewResponse> reviews, int page, int size, long total,
                                      boolean hasMore) {
}
