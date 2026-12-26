package com.shop.order.application;

import java.time.LocalDate;

/** How many orders we bring in one window on one day. Cancelled orders do not count. */
public record BookedSlot(Long windowId, LocalDate day, long orders) {
}
