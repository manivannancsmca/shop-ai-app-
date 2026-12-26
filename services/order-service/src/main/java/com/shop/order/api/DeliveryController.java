package com.shop.order.api;

import com.shop.order.application.DeliveryService;
import com.shop.order.domain.ShopTime;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The delivery times for the checkout. */
@RestController
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping("/api/delivery-slots")
    public DeliverySlotsResponse list(@RequestParam @NotNull @Pattern(regexp = "[0-9]{6}") String pinCode) {
        return DeliverySlotsResponse.from(deliveryService.findSlots(pinCode, ShopTime.now()));
    }
}
