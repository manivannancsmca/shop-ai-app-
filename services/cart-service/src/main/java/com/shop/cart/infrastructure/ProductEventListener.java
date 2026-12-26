package com.shop.cart.infrastructure;

import com.shop.cart.application.ProductCopyService;
import com.shop.events.ProductEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** A product changed: update the name, price and photo that the cart shows. */
@Component
public class ProductEventListener {

    private static final String TOPIC = "product.events.v1";

    private final AvroEventReader avroEventReader;
    private final ProductCopyService productCopyService;

    public ProductEventListener(AvroEventReader avroEventReader, ProductCopyService productCopyService) {
        this.avroEventReader = avroEventReader;
        this.productCopyService = productCopyService;
    }

    @KafkaListener(topics = TOPIC)
    public void onProductEvent(byte[] message) {
        productCopyService.apply((ProductEvent) avroEventReader.read(TOPIC, message));
    }
}
