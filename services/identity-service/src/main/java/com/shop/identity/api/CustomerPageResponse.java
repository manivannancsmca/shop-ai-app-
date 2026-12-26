package com.shop.identity.api;

import java.util.List;

/** @param correctedText the words of the search without the typing mistake. Null if there was none */
public record CustomerPageResponse(List<CustomerResponse> customers, int page, int size, long total, String correctedText) {
}
