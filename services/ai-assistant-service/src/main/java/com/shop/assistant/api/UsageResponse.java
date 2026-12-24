package com.shop.assistant.api;

/** How much of today's allowance is used, from 0 to 100. */
public record UsageResponse(int usedPercent) {
}
