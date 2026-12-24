package com.shop.productcommand.api;

import java.util.List;

public record AdminReviewPageResponse(List<AdminReviewResponse> reviews, int page, int size, long total) {
}
