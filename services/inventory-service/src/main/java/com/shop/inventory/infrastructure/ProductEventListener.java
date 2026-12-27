package com.shop.inventory.infrastructure;

import com.shop.events.ProductEvent;
import com.shop.inventory.application.StockService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Learns about products from product-command-service, so every published product gets a stock row. */
@Component
public class ProductEventListener {

    private static final String TOPIC = "product.events.v1";

    private final AvroEventReader avroEventReader;
    private final StockService stockService;

    public ProductEventListener(AvroEventReader avroEventReader, StockService stockService) {
        this.avroEventReader = avroEventReader;
        this.stockService = stockService;
    }

    @KafkaListener(topics = TOPIC)
    public void onProductEvent(byte[] message) {
        ProductEvent event = (ProductEvent) avroEventReader.read(TOPIC, message);
        stockService.saveProduct(event.getProductId(), event.getSku(), event.getName(), event.getVersion(),
                event.getStatus().equals("PUBLISHED"));
    }
}
