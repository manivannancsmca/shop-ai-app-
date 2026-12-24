package com.shop.assistant.api;

/**
 * usedPercent: how much of today's allowance is used, from 0 to 100.
 * assistantOn: false if the admin switched the assistant off. Then the page shows no input.
 */
public record UsageResponse(int usedPercent, boolean assistantOn) {
}
