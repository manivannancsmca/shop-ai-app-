package com.shop.order.domain;

import java.util.Optional;

/**
 * Only in these cities, a customer can choose a delivery time. We look at the start of the PIN code and not at the
 * name of the city, because customers write "Bangalore", "bengaluru" or "Blr".
 */
public enum BigCity {

    AHMEDABAD("Ahmedabad", "380"),
    BENGALURU("Bengaluru", "560"),
    CHENNAI("Chennai", "600"),
    DELHI("Delhi", "110"),
    HYDERABAD("Hyderabad", "500"),
    KOLKATA("Kolkata", "700"),
    MUMBAI("Mumbai", "400"),
    PUNE("Pune", "411");

    private final String title;
    private final String pinStart;

    BigCity(String title, String pinStart) {
        this.title = title;
        this.pinStart = pinStart;
    }

    /** Empty for every other place. */
    public static Optional<BigCity> find(String pinCode) {
        for (BigCity city : values()) {
            if (pinCode.startsWith(city.pinStart)) {
                return Optional.of(city);
            }
        }
        return Optional.empty();
    }

    public String getTitle() {
        return title;
    }
}
