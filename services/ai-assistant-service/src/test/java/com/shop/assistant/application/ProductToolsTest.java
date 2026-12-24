package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The model sends strange values in these tests, as we saw it in real chats. */
class ProductToolsTest {

    private static final Product LAPTOP = new Product(1L, "Arulon Book 14", "A quiet laptop.",
            "Arulon", "Laptops", new BigDecimal("57990"), "INR", Map.of(), 2);
    private static final Product MOUSE = new Product(2L, "Drift mouse", "A small mouse.",
            "Drift", "Keyboards and mice", new BigDecimal("1299"), "INR", Map.of(), 10);
    private static final BigDecimal LIMIT = new BigDecimal("60000");

    private final ProductClient client = mock(ProductClient.class); // finds nothing, if a test does not say more

    @Test
    void aProductNameInTheQuestionWinsOverAWrongCategory() {
        String question = "How heavy is the arulon book 14?";
        when(client.findProducts(question, null, null)).thenReturn(List.of(LAPTOP, MOUSE));

        ProductTools tools = new ProductTools(client, question);
        tools.findProducts(null, "Keyboards and mice");

        assertEquals(List.of(LAPTOP), tools.getFound());
    }

    @Test
    void thePriceLimitOfTheQuestionIsUsed() {
        when(client.findProducts("light", "Laptops", LIMIT)).thenReturn(List.of(LAPTOP));

        assertEquals(1, new ProductTools(client, "Light laptop under 60,000").findProducts("light", "Laptops").size());
    }

    @Test
    void showsTheCategoryWhenTheWordsFindNothing() {
        when(client.findProducts(null, "Laptops", null)).thenReturn(List.of(LAPTOP));

        var products = new ProductTools(client, "Silent laptop").findProducts("silent", "laptops");

        assertEquals("only 2 left", products.get(0).stock());
    }

    @Test
    void anEmptySearchFindsNothing() {
        when(client.findProducts(null, null, null)).thenReturn(List.of(LAPTOP, MOUSE));

        ProductTools tools = new ProductTools(client, "Do you sell washing machines?");

        assertEquals(List.of(), tools.findProducts("", null));
        assertEquals(List.of(), tools.findProducts(" ", "Washing machines"));
    }
}
