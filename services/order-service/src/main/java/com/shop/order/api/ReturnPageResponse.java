package com.shop.order.api;

import java.util.List;

public record ReturnPageResponse(List<ReturnResponse> returns, int page, int size, long total) {
}
