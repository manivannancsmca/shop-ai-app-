package com.shop.order.application;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** The delivery time that the customer chose from the list. The server knows the hours. */
public record ChosenDelivery(@NotNull Long windowId, @NotNull LocalDate day) {
}
