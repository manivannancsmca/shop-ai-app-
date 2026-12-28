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

    private static final Product BREAD = new Product(1L, "Whole Wheat Bread", "A soft bread.",
            "Daily Oven", "Bakery", new BigDecimal("150"), "INR", Map.of(), 2, 4.3, 12);
    private static final Product MILK = new Product(2L, "Fresh Milk", "Fresh cow milk.",
            "Morning Farm", "Dairy & Eggs", new BigDecimal("190"), "INR", Map.of(), 10, 4.3, 12);
    private static final String TOKEN = "token-1";
    private static final BigDecimal LIMIT = new BigDecimal("200");

    private final CommerceClient client = mock(CommerceClient.class); // finds nothing, if a test does not say more

    @Test
    void aProductNameInTheQuestionWinsOverAWrongCategory() {
        String question = "How heavy is the whole wheat bread?";
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(BREAD, MILK));

        ProductTools tools = new ProductTools(client, TOKEN, question, List.of());
        tools.findProducts(null, "Dairy & Eggs");

        assertEquals(List.of(BREAD), tools.getFound());
    }

    @Test
    void thePriceLimitOfTheQuestionIsUsed() {
        when(client.findProducts(TOKEN, "soft", "Bakery", LIMIT)).thenReturn(List.of(BREAD));

        assertEquals(1, new ProductTools(client, TOKEN, "Soft bread under 200", List.of()).findProducts("soft", "Bakery").size());
    }

    @Test
    void showsTheCategoryWhenTheWordsFindNothing() {
        when(client.findProducts(TOKEN, null, "Bakery", null)).thenReturn(List.of(BREAD));

        var products = new ProductTools(client, TOKEN, "Sweet bread", List.of()).findProducts("sweet", "bakery");

        assertEquals("only 2 left", products.get(0).stock());
    }

    @Test
    void theFirstWordOfACategoryIsEnough() {
        when(client.findProducts(TOKEN, null, "Dairy & Eggs", null)).thenReturn(List.of(MILK));

        ProductTools tools = new ProductTools(client, TOKEN, "Something for the morning?", List.of());

        assertEquals(1, tools.findProducts("", "Dairy \u26f9").size());
        assertEquals(0, tools.findProducts("", "Dairy machines").size());
        assertEquals(0, tools.findProducts("", "\u26f9").size());
    }

    @Test
    void anEmptySearchFindsNothing() {
        when(client.findProducts(TOKEN, null, null, null)).thenReturn(List.of(BREAD, MILK));

        ProductTools tools = new ProductTools(client, TOKEN, "Do you sell washing machines?", List.of());

        assertEquals(List.of(), tools.findProducts("", null));
        assertEquals(List.of(), tools.findProducts(" ", "Washing machines"));
    }

    @Test
    void oneWordOfTheNameIsEnoughForAnEmptySearch() {
        String question = "Do you sell breads?";
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(MILK, BREAD));

        ProductTools tools = new ProductTools(client, TOKEN, question, List.of());
        tools.findProducts("", "");

        assertEquals(List.of(BREAD), tools.getFound());
    }

    @Test
    void findsTheProductWhenTheCategoryIsWrong() {
        String question = "I need milk for a cake";
        when(client.findProducts(TOKEN, "milk", "Bakery", null)).thenReturn(List.of(BREAD));
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(BREAD, MILK));

        ProductTools tools = new ProductTools(client, TOKEN, question, List.of());
        tools.findProducts("milk", "Bakery");

        assertEquals(List.of(MILK, BREAD), tools.getFound());
    }

    @Test
    void anEmptySearchForItTakesTheLastProduct() {
        ProductTools tools = new ProductTools(client, TOKEN, "How much is it?", List.of(MILK));

        tools.findProducts("", "");

        assertEquals(List.of(MILK), tools.getFound());
    }

    @Test
    void onePackMeansTheLastProduct() {
        String question = "How many pieces are in one pack?";
        when(client.findProducts(TOKEN, "pack", null, null)).thenReturn(List.of(BREAD));

        ProductTools tools = new ProductTools(client, TOKEN, question, List.of(MILK));
        tools.findProducts("pack", null);

        assertEquals(List.of(MILK, BREAD), tools.getFound());
    }

    /** Then the model does not need to choose the search words, and the customer gets the answer much faster. */
    @Test
    void aWordOfTheNameIsSure() {
        String question = "Which bread is good for toast?";
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(MILK, BREAD));

        ProductTools tools = new ProductTools(client, TOKEN, question, List.of());

        assertEquals(List.of(BREAD), tools.findSureProducts());
        assertEquals(List.of(BREAD), tools.getFound());
    }

    @Test
    void theFullNameIsSurerThanOneWord() {
        Product toned = new Product(3L, "Toned Milk", "Light milk.", "Morning Farm", "Dairy & Eggs",
                new BigDecimal("60"), "INR", Map.of(), 10, null, 0);
        String question = "How long does fresh milk stay good?";
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(toned, MILK));

        assertEquals(List.of(MILK), new ProductTools(client, TOKEN, question, List.of()).findSureProducts());
    }

    @Test
    void sureProductsAreNotOverThePriceLimit() {
        String question = "Bread under 200 rupees";
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(BREAD, MILK));
        when(client.findProducts(TOKEN, question, null, LIMIT)).thenReturn(List.of(BREAD));

        assertEquals(List.of(BREAD), new ProductTools(client, TOKEN, question, List.of()).findSureProducts());
    }

    @Test
    void itMeansTheLastProductsForSure() {
        String question = "How many pieces are in one pack?";
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(BREAD));

        assertEquals(List.of(MILK), new ProductTools(client, TOKEN, question, List.of(MILK)).findSureProducts());
    }

    /** The question is about the milk. The noodles only have the word "pack" in their name. */
    @Test
    void packIsNotAProduct() {
        Product noodles = new Product(3L, "Masala Noodles Family Pack", "Four packs.", "Happy Bites",
                "Noodles & Pasta", new BigDecimal("55"), "INR", Map.of(), 10, null, 0);
        String question = "How many are in one pack?";
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(noodles));

        assertEquals(List.of(MILK), new ProductTools(client, TOKEN, question, List.of(MILK)).findSureProducts());
    }

    /** With "snack under 200 rupees" the search found spinach. Our code checks the price, so the search needs only "snack". */
    @Test
    void theSearchDoesNotGetThePrice() {
        when(client.findProducts(TOKEN, "A snack", null, LIMIT)).thenReturn(List.of(BREAD));

        ProductTools tools = new ProductTools(client, TOKEN, "A snack under 200 rupees", List.of());
        tools.findProducts("A snack under 200 rupees", null);

        assertEquals(List.of(BREAD), tools.getFound());
    }

    @Test
    void somethingForTheMorningIsNotSure() {
        String question = "Something for the morning?";
        when(client.findProducts(TOKEN, question, null, null)).thenReturn(List.of(BREAD, MILK));

        ProductTools tools = new ProductTools(client, TOKEN, question, List.of());

        assertEquals(List.of(), tools.findSureProducts());
        assertEquals(List.of(), tools.getFound());
    }

    /** The customer wants to wash clothes. The face wash has the word "wash" in its name, but it is wrong. */
    @Test
    void theWordAfterToIsNotTheProduct() {
        Product faceWash = new Product(3L, "Aloe Face Wash", "Cleans the face.", "Soft Leaf", "Personal Care",
                new BigDecimal("165"), "INR", Map.of(), 10, null, 0);
        Product handSoap = new Product(4L, "Hand Soap", "Soft for the skin.", "Soft Leaf", "Personal Care",
                new BigDecimal("110"), "INR", Map.of(), 10, null, 0);
        String clothes = "I need something to wash my clothes";
        String hands = "Something to wash my hands";
        when(client.findProducts(TOKEN, clothes, null, null)).thenReturn(List.of(faceWash, handSoap));
        when(client.findProducts(TOKEN, hands, null, null)).thenReturn(List.of(faceWash, handSoap));

        assertEquals(List.of(), new ProductTools(client, TOKEN, clothes, List.of()).findSureProducts());
        assertEquals(List.of(handSoap), new ProductTools(client, TOKEN, hands, List.of()).findSureProducts());
    }

    @Test
    void theDescriptionHelpsIfNothingElseFits() {
        String need = "I need something soft";
        String toys = "Do you sell soft toys?";
        when(client.findProducts(TOKEN, need, null, null)).thenReturn(List.of(MILK, BREAD));
        when(client.findProducts(TOKEN, toys, null, null)).thenReturn(List.of(MILK, BREAD));

        assertEquals(1, new ProductTools(client, TOKEN, need, List.of()).findProducts("", "").size());
        assertEquals(0, new ProductTools(client, TOKEN, toys, List.of()).findProducts("", "").size());
    }
}
