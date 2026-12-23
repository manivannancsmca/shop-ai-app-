package com.shop.order.domain;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Embeddable
public record DeliveryAddress(
        @NotBlank @Size(max = 100) String fullName,
        @NotNull @Pattern(regexp = "[0-9]{10}", message = "Enter a 10-digit mobile number.") String mobile,
        @NotBlank @Size(max = 300) String street,
        @NotBlank @Size(max = 100) String city,
        @NotNull @Pattern(regexp = "[0-9]{6}", message = "Enter a 6-digit PIN code.") String pinCode) {
}
