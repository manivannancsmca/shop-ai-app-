package com.shop.productcommand.application;

import com.shop.events.ProductEvent;
import com.shop.productcommand.domain.Category;
import com.shop.productcommand.domain.OutboxEvent;
import com.shop.productcommand.domain.Product;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ProductEventServiceTest {

    // "mock://" is a Schema Registry in memory, so this test needs no Docker
    private static final Map<String, Object> CONFIG = Map.of(
            "schema.registry.url", "mock://test",
            "specific.avro.reader", true);

    @Test
    void savedEventCanBeReadBack() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        KafkaAvroSerializer serializer = new KafkaAvroSerializer();
        serializer.configure(CONFIG, false);
        KafkaAvroDeserializer deserializer = new KafkaAvroDeserializer();
        deserializer.configure(CONFIG, false);

        Product product = new Product("LAP-1042", "Arulon Book 14", "A quiet laptop", "Arulon",
                new Category("Laptops"), new BigDecimal("57990"), Map.of("Weight", "1.3 kg"));
        // Normally the database sets these two values
        ReflectionTestUtils.setField(product, "id", 1L);
        ReflectionTestUtils.setField(product, "version", 2L);
        product.changePhoto("photo-1");

        new ProductEventService(repository, serializer).saveEvent("PriceChanged", product);

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        ProductEvent event = (ProductEvent) deserializer.deserialize(
                "product.events.v1", saved.getValue().getPayload());

        assertEquals("PriceChanged", event.getEventType());
        assertEquals(2L, event.getVersion());
        assertEquals(new BigDecimal("57990.0000"), event.getPrice());
        assertEquals("1.3 kg", event.getAttributes().get("Weight"));
        assertEquals("photo-1", event.getPhotoId());
    }
}
