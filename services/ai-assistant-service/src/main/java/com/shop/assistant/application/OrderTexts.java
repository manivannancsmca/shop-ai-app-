package com.shop.assistant.application;

import com.shop.assistant.domain.Order;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Writes an order as simple sentences. A small model understands them better than JSON. */
public final class OrderTexts {

    private static final Set<String> FINISHED = Set.of("DELIVERED", "CANCELLED", "REFUND_PENDING", "REFUNDED");

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));

    private OrderTexts() {
    }

    public static String write(Order order) {
        String products = order.items().stream()
                .map(item -> item.quantity() + " x " + item.name())
                .collect(Collectors.joining(", "));
        String text = "Order " + order.orderNumber() + " with " + products + ". "
                + writePrice(order) + " "
                + "Placed on " + date(order.placedAt()) + ". "
                + "Status since " + date(order.statusSince()) + ": " + order.statusMeaning();
        if (order.trackingNumber() != null) {
            text += " Courier: " + order.courier() + ". Tracking number: " + order.trackingNumber() + ".";
        }
        if (!FINISHED.contains(order.status())) {
            text += order.deliveryTime() == null ? " The exact day of delivery is not fixed yet." : deliveryText(order);
        }
        return text;
    }

    /** A short answer without the model: "Your order KD-1: The order is cancelled. Nothing will be sent." */
    public static String writeStatus(Order order) {
        String status = order.statusMeaning().replace("the customer", "you");
        String text = "Your order " + order.orderNumber() + ": " + status;
        return order.deliveryTime() == null || FINISHED.contains(order.status()) ? text : text + deliveryText(order);
    }

    private static String deliveryText(Order order) {
        return " The chosen delivery time is " + order.deliveryTime() + ".";
    }

    private static String writePrice(Order order) {
        String price = order.total().stripTrailingZeros().toPlainString() + " rupees.";
        return switch (order.status()) {
            case "PLACED", "STOCK_RESERVED" -> "It is not paid yet. The price is " + price;
            case "CANCELLED" -> "The price was " + price;
            default -> "The customer paid " + price;
        };
    }

    private static String date(Instant time) {
        return DATE.format(time);
    }
}
