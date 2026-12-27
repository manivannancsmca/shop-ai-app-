package com.shop.productcommand.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** @param photoIds all extra photos of the product, in the new order */
public record ChangePhotoOrderRequest(@NotNull @Size(max = 20) List<@NotNull String> photoIds) {
}
