package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.ComparisonRow;
import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompareAnswerServiceTest {

    private static final Product FRESH_MILK = product(1, "Fresh Milk", "Dairy & Eggs", "190", "1 L");
    private static final Product TONED_MILK = product(2, "Toned Milk", "Dairy & Eggs", "56", "1 L");
    private static final Product CONDENSED_MILK = product(3, "Condensed Milk", "Dairy & Eggs", "145", "400 g");
    private static final Product ASSAM_TEA = product(4, "Assam Tea", "Tea & Coffee", "240", "500 g");
    private static final Product CHAI = product(5, "Masala Chai Tea", "Tea & Coffee", "210", "250 g");
    private static final Product RICE = product(6, "Basmati Rice", "Pantry & Staples", "320", "1 kg");
    private static final Product RICE_FLOUR = product(7, "Rice Flour", "Flour & Sugar", "60", "1 kg");
    private static final Product TOMATOES = product(8, "Fresh Tomatoes", "Fruits & Vegetables", "90", "1 kg");

    private final CommerceClient shop = mock(CommerceClient.class);
    private final ChatRepository chats = mock(ChatRepository.class);
    private final CompareAnswerService service = new CompareAnswerService(new ProductFinder(shop, chats), shop);

    @Test
    void showsTheFactsOfBothProducts() {
        find("fresh milk", FRESH_MILK, TONED_MILK, CONDENSED_MILK);
        find("toned milk", TONED_MILK, FRESH_MILK, CONDENSED_MILK);

        Answer answer = ask("Compare fresh milk and toned milk");

        assertEquals("Here are Fresh Milk and Toned Milk side by side.\nLowest price: Toned Milk, ₹56.", answer.text());
        assertEquals(List.of(FRESH_MILK, TONED_MILK), answer.products());
        assertEquals(List.of("₹190", "₹56"), row(answer, "Price"));
        assertEquals(List.of("1 L", "1 L"), row(answer, "Pack"));
        assertEquals(List.of("In stock", "In stock"), row(answer, "Stock"));
        assertEquals(List.of("No reviews yet", "No reviews yet"), row(answer, "Rating"));
        assertEquals(List.of("Kadai", "Kadai"), row(answer, "Brand"));
        assertEquals(List.of("Good.", "Good."), row(answer, "Good to know"));
    }

    @Test
    void productsWithoutAPackHaveNoLineForIt() {
        find("steel pan", withoutPack(1, "Steel Pan"));
        find("iron pan", withoutPack(2, "Iron Pan"));

        Answer answer = ask("Compare the steel pan with the iron pan");

        assertTrue(answer.comparison().stream().noneMatch(row -> row.title().equals("Pack")));
    }

    /** 500 g for ₹240 is cheaper than 250 g for ₹210. */
    @Test
    void differentPacksAreComparedForTheSameAmount() {
        find("teas", CHAI, ASSAM_TEA);

        Answer answer = ask("Compare your teas");

        assertEquals("Here are Masala Chai Tea and Assam Tea side by side.\n"
                + "Lowest price for the same amount: Assam Tea, ₹48 for 100 g.", answer.text());
        assertEquals(List.of("₹84", "₹48"), row(answer, "Price for 100 g"));
    }

    @Test
    void litresAndGramsCannotBeCompared() {
        find("toned milk", TONED_MILK);
        find("condensed milk", CONDENSED_MILK);

        Answer answer = ask("Compare toned milk and condensed milk");

        assertTrue(answer.text().endsWith("Lowest price: Toned Milk, ₹56. But the packs are different, so please look at the size too."),
                answer.text());
        assertTrue(answer.comparison().stream().noneMatch(row -> row.title().startsWith("Price for")));
    }

    @Test
    void saysWhatIsOutOfStockAndWhatCustomersLike() {
        Product a = new Product(1L, "Toor Dal", "A.", "Kadai", "Pulses", new BigDecimal("1165.5"), "INR",
                Map.of("Pack", "1 kg"), 0, 4.5, 2);
        Product b = new Product(2L, "Moong Dal", "B.", "Kadai", "Pulses", new BigDecimal("1165.5"), "INR",
                Map.of("Pack", "1 kg", "Storage", "Keep dry"), 3, 3.0, 1);
        find("toor dal", a);
        find("moong dal", b);

        Answer answer = ask("toor dal vs moong dal");

        assertEquals("Here are Toor Dal and Moong Dal side by side.\nThey have the same price: ₹1,165.50.\n"
                + "Best rating: Toor Dal, 4.5 out of 5 stars.\nOut of stock: Toor Dal.", answer.text());
        assertEquals(List.of("Out of stock", "Only 3 left"), row(answer, "Stock"));
        assertEquals(List.of("4.5 out of 5 (2 reviews)", "3 out of 5 (1 review)"), row(answer, "Rating"));
        assertEquals(List.of("-", "Keep dry"), row(answer, "Storage"));
    }

    /** Rice flour has the word "rice" in its name, but it is no rice. */
    @Test
    void aKindOfProductIsTheLastWordOfTheName() {
        find("rice", RICE, RICE_FLOUR);

        Answer answer = ask("Compare two kinds of rice for me");

        assertEquals("We have only one product like this: Basmati Rice. So there is nothing to compare.", answer.text());
        assertEquals(List.of(RICE), answer.products());
        assertEquals(List.of(), answer.comparison());
    }

    @Test
    void theCustomerCanSayHowMany() {
        find("milk", FRESH_MILK, TONED_MILK, CONDENSED_MILK);

        assertEquals(List.of(FRESH_MILK, TONED_MILK), ask("Compare two kinds of milk").products());
        assertEquals(3, ask("Compare your milk").products().size());
    }

    /** "fresh and toned milk": without the word "milk", "fresh" would find the tomatoes. */
    @Test
    void theWordAtTheEndCountsForBoth() {
        find("fresh", TOMATOES, FRESH_MILK);
        find("fresh milk", FRESH_MILK, TONED_MILK);
        find("toned milk", TONED_MILK, FRESH_MILK);

        assertEquals(List.of(FRESH_MILK, TONED_MILK), ask("Compare fresh and toned milk").products());
    }

    @Test
    void theSameProductIsNotComparedWithItself() {
        find("milk", FRESH_MILK, TONED_MILK);
        find("fresh milk", FRESH_MILK, TONED_MILK);

        assertEquals(List.of(TONED_MILK, FRESH_MILK), ask("Compare milk and fresh milk").products());
    }

    @Test
    void comparesTheLastProducts() {
        last(FRESH_MILK, TONED_MILK);

        assertEquals(List.of(FRESH_MILK, TONED_MILK), ask("Which one is cheaper?").products());
    }

    @Test
    void comparesTheLastProductWithANewOne() {
        last(FRESH_MILK);
        find("toned milk", TONED_MILK);

        assertEquals(List.of(FRESH_MILK, TONED_MILK), ask("Compare it with toned milk").products());
    }

    @Test
    void saysWhatWeDoNotHave() {
        find("toned milk", TONED_MILK);
        find("oat milk", FRESH_MILK, TONED_MILK);

        Answer answer = ask("Compare toned milk and oat milk");

        assertEquals("I did not find \"oat milk\" in our shop, so I cannot compare it. Here is Toned Milk.", answer.text());
        assertEquals(List.of(TONED_MILK), answer.products());
    }

    /** Then the next kind of question tries it, for example our rules or the model. */
    @Test
    void doesNotAnswerWithoutProducts() {
        find("return", FRESH_MILK);
        find("toned milk", TONED_MILK);

        assertNull(ask("What is the difference between return and exchange?"));
        assertNull(ask("Compare them"));
        assertNull(ask("Which is better, toned milk or water?")); // perhaps not a comparison of products
    }

    /** "Which is better for biryani, rice or water?" is no question about our water bottle. */
    @Test
    void aWordInTheMiddleOfANameIsNotEnoughForAnUnclearQuestion() {
        find("rice", RICE);
        find("water", withoutPack(9, "Steel Water Bottle"));
        find("yogurt", withoutPack(10, "Yogurt Cup"));

        assertNull(ask("Which is better, rice or water?"));
        assertEquals(2, ask("Which is better, rice or yogurt?").products().size());
        assertEquals(2, ask("Compare rice and water").products().size());
    }

    @Test
    void usesThePriceLimitOfTheQuestion() {
        ask("Compare your teas under 250 rupees");

        verify(shop).findProducts(any(), eq("teas"), any(), eq(new BigDecimal("250")));
    }

    private void find(String text, Product... products) {
        when(shop.findProducts(any(), eq(text), any(), any())).thenReturn(List.of(products));
    }

    private void last(Product... products) {
        when(chats.findLastProducts(any(), any())).thenReturn(Arrays.stream(products).map(Product::name).toList());
        for (Product product : products) {
            find(product.name(), product);
        }
    }

    private Answer ask(String question) {
        return service.answer(new Customer("customer-1", "token"), "chat-1", CompareQuestion.find(question));
    }

    private static List<String> row(Answer answer, String title) {
        return answer.comparison().stream().filter(row -> row.title().equals(title)).findFirst()
                .map(ComparisonRow::values).orElseThrow();
    }

    private static Product withoutPack(long id, String name) {
        return new Product(id, name, "Good.", "Kadai", "Kitchen", BigDecimal.TEN, "INR", Map.of(), 10, null, 0);
    }

    private static Product product(long id, String name, String category, String price, String pack) {
        return new Product(id, name, "Good.", "Kadai", category, new BigDecimal(price), "INR", Map.of("Pack", pack), 10,
                null, 0);
    }
}
