package com.shop.identity.api;

import java.util.List;

public record CustomerPageResponse(List<CustomerResponse> customers, int page, int size, long total) {
}
