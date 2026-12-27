package com.shop.assistant.application;

import com.shop.assistant.application.TopicFinder.FoundTopic;
import com.shop.assistant.domain.AdminTopic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminQuestionServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);

    private final TopicFinder topicFinder = mock(TopicFinder.class);
    private final AdminQuestionService service = new AdminQuestionService(topicFinder,
            new SearchWords(new ClassPathResource("admin/common-words.txt")));

    AdminQuestionServiceTest() throws IOException {
    }

    @Test
    void findsTopicStatusAndWord() {
        found(AdminTopic.ORDERS, 0.8);

        AdminQuestion question = ask("Did we send the shipped order of Ravi?", null, null);

        assertEquals(AdminTopic.ORDERS, question.topic());
        assertTrue(question.sure());
        assertEquals("SHIPPED", question.status());
        assertEquals("Ravi", question.word());
        assertEquals(List.of(AdminTopic.PAYMENTS, AdminTopic.TODO), question.others()); // not OTHER, and STOCK is much worse
    }

    @Test
    void aLowSimilarityIsNotSure() {
        found(AdminTopic.SALES, 0.5);

        AdminQuestion question = ask("Give me the figures", null, null);

        assertFalse(question.sure());
        assertEquals(3, question.others().size()); // the admin needs a real choice
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Where is KD-10023?                | ORDER     | 10023",
            "show order 10023                  | ORDER     | 10023",
            "ravi@example.com                  | CUSTOMERS | ravi@example.com",
            "When does FESTIVE15 end?          | COUPONS   | FESTIVE15"})
    void someTextsDoNotNeedTheModel(String text, AdminTopic topic, String word) {
        AdminQuestion question = ask(text, null, null);

        assertEquals(topic, question.topic());
        assertEquals(word, question.word());
        verifyNoInteractions(topicFinder);
    }

    @Test
    void andLastMonthContinuesTheQuestionBefore() {
        found(AdminTopic.DELIVERY, 0.6);

        AdminQuestion question = ask("And last month?", null, AdminTopic.SALES);

        assertEquals(AdminTopic.SALES, question.topic());
        assertEquals(LocalDate.of(2026, 11, 1), question.from());
        assertEquals(LocalDate.of(2026, 11, 30), question.to());
    }

    @Test
    void afterOneOrderItContinuesWithTheList() {
        found(AdminTopic.DELIVERY, 0.6);

        assertEquals(AdminTopic.ORDERS, ask("And yesterday?", null, AdminTopic.ORDER).topic());
        assertEquals(AdminTopic.DELIVERY, ask("And yesterday?", null, AdminTopic.OTHER).topic());
    }

    @Test
    void andTheReturnsIsANewTopic() {
        found(AdminTopic.RETURNS, 0.8);

        assertEquals(AdminTopic.RETURNS, ask("And the returns?", null, AdminTopic.ORDERS).topic());
    }

    @Test
    void aPriceLimitIsAboutProductsAndNotAboutTheStock() {
        found(AdminTopic.STOCK, 0.8);

        AdminQuestion question = ask("how many product below 150 ruppes ?", null, null);

        assertEquals(AdminTopic.PRODUCTS, question.topic());
        assertTrue(question.sure());
        assertNull(question.minPrice());
        assertEquals(new BigDecimal("149.99"), question.maxPrice());
        assertEquals("", question.word());
    }

    @Test
    void aPriceLimitAndAProduct() {
        found(AdminTopic.BEST_SELLERS, 0.5); // wrong and not sure, but a price without "orders" or "payments" is clear

        AdminQuestion question = ask("Which rice products are above 100 rupees?", null, null);

        assertTrue(question.sure());
        assertEquals("rice", question.word());
        assertEquals(new BigDecimal("100.01"), question.minPrice());
    }

    @Test
    void ordersWithAnAmountStayOrders() {
        found(AdminTopic.ORDERS, 0.8);

        AdminQuestion question = ask("Which orders are above 1500 rupees?", null, null);

        assertEquals(AdminTopic.ORDERS, question.topic());
        assertEquals("", question.word());
        assertEquals(new BigDecimal("1500.01"), question.minPrice());
        verify(topicFinder).find("Which orders are ?"); // the number confuses the model
    }

    @Test
    void aNumberOfPiecesIsNoPrice() {
        found(AdminTopic.STOCK, 0.8);

        AdminQuestion question = ask("How many products are below 5 in stock?", null, null);

        assertEquals(AdminTopic.STOCK, question.topic());
        assertNull(question.maxPrice());
        assertEquals("", question.word());
    }

    @Test
    void andBelow100ContinuesTheProducts() {
        found(AdminTopic.DELIVERY, 0.6);

        AdminQuestion question = ask("And below 100?", null, AdminTopic.PRODUCTS);

        assertEquals(AdminTopic.PRODUCTS, question.topic());
        assertEquals(new BigDecimal("99.99"), question.maxPrice());
    }

    @Test
    void aLimitWithoutRupeesIsAPriceIfTheTopicIsTheStock() {
        found(AdminTopic.STOCK, 0.8);

        AdminQuestion question = ask("Is there any soap under 50?", null, null);

        assertEquals(AdminTopic.PRODUCTS, question.topic());
        assertEquals(new BigDecimal("49.99"), question.maxPrice());
        assertEquals("soap", question.word());
    }

    @Test
    void aLimitOfAnotherTopicIsNoPrice() {
        found(AdminTopic.VISITORS, 0.8);

        AdminQuestion question = ask("Did the visits go above 500?", null, null);

        assertEquals(AdminTopic.VISITORS, question.topic());
        assertNull(question.minPrice());
    }

    @Test
    void below100ContinuesTheProducts() {
        found(AdminTopic.DELIVERY, 0.5);

        AdminQuestion question = ask("below 100", null, AdminTopic.PRODUCTS);

        assertEquals(AdminTopic.PRODUCTS, question.topic());
        assertEquals(new BigDecimal("99.99"), question.maxPrice());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "And below 500?       | ORDERS",
            "below 500?           | ORDERS",
            "below 500 rupees?    | PAYMENTS",
            "below 500 rupees?    | RETURNS"})
    void aPriceAloneContinuesTheOrdersAndThePayments(String text, AdminTopic earlier) {
        found(AdminTopic.DELIVERY, 0.5);

        AdminQuestion question = ask(text, null, earlier);

        assertEquals(earlier, question.topic());
        assertEquals(new BigDecimal("499.99"), question.maxPrice());
        assertEquals("", question.word());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "orders with a total above 1000 | SALES    | ORDERS",
            "Which orders cost below 1000?  | PRODUCTS | ORDERS",
            "payments above 1000            | SALES    | PAYMENTS",
            "returns above 1000             | STOCK    | RETURNS",
            "returned products above 1000   | RETURNS  | RETURNS",
            "returns with a refund over 1000 | PAYMENTS | RETURNS",
            "refunds above 1000             | PAYMENTS | PAYMENTS",
            "Did we sell for above 1000?    | SALES    | SALES",
            "How many orders this month?    | SALES    | SALES",
            "orders with above 3 stars      | REVIEWS  | REVIEWS"})
    void aPriceOfOrdersAndPaymentsIsNotInTheSales(String text, AdminTopic best, AdminTopic right) {
        found(best, 0.8);

        assertEquals(right, ask(text, null, null).topic());
    }

    @Test
    void aProductWithAPriceIsNewAfterAQuestionAboutOrders() {
        found(AdminTopic.STOCK, 0.8);

        AdminQuestion question = ask("soap below 200 rupees", null, AdminTopic.ORDERS);

        assertEquals(AdminTopic.PRODUCTS, question.topic());
        assertEquals("soap", question.word());
    }

    @Test
    void whoPaidMoreThan1000HasAPrice() {
        found(AdminTopic.PAYMENTS, 0.8);

        assertEquals(new BigDecimal("1000.01"), ask("Who paid more than 1000?", null, null).minPrice());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Which products have less than 5 in stock? | 5",
            "Do we have rice in bags of 25 kg?         | 25 kg",
            "What was sold in the last 7 days?         |",
            "Is soap below 50 rupees in stock?         |",
            "Show the top 5 products                   |",
            "Which products are low in stock?          |"})
    void saysWhichNumberItDidNotUse(String text, String number) {
        found(AdminTopic.STOCK, 0.8);

        assertEquals(number, ask(text, null, null).unusedNumber());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "rice 5 kg                         | rice         | 5 kg",
            "sugar 1kg                         | sugar        | 1kg",
            "1.5 litre oil                     | oil          | 1.5 litre",
            "Basmati Rice 500 g                | Basmati Rice | 500 g",
            "Is there rice in 5 kg bags?       | rice         | 5 kg",
            "Is there rice in bags of 25 kg?   | rice         | 25 kg",
            "rice 5 kg below 300 rupees        | rice         | 5 kg"})
    void aSizeIsAboutProducts(String text, String word, String size) {
        found(AdminTopic.ORDERS, 0.5); // not sure

        AdminQuestion question = ask(text, null, null);

        assertEquals(AdminTopic.PRODUCTS, question.topic());
        assertTrue(question.sure());
        assertEquals(word, question.word());
        assertEquals(size, question.unusedNumber());
    }

    @Test
    void cookingRiceIsNoProductQuestion() {
        found(AdminTopic.OTHER, 0.5);

        assertFalse(ask("How do I cook 5 kg rice?", null, null).sure());
    }

    @Test
    void aClearTopicIsMoreImportantThanTheSize() {
        found(AdminTopic.STOCK, 0.8);

        AdminQuestion question = ask("How much 5 kg rice do we have?", null, null);

        assertEquals(AdminTopic.STOCK, question.topic());
        assertEquals("rice", question.word());
        assertEquals("5 kg", question.unusedNumber());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "rice              | rice",
            "Basmati Rice?     | Basmati Rice",
            "Ravi Kumar        | Ravi Kumar",
            "Test Customer     | Test Customer",
            "Test Custmer      | Test Customer",
            "test customer     | test customer",
            "vegetables        | vegetable",
            "show me bananas   | banana"})
    void onlyANameIsASearch(String text, String word) {
        found(AdminTopic.ALERTS, 0.5);

        AdminQuestion question = ask(text, null, null);

        assertEquals(AdminTopic.SEARCH, question.topic());
        assertTrue(question.sure());
        assertEquals(word, question.word());
        assertEquals(List.of(AdminTopic.STOCK, AdminTopic.ORDERS, AdminTopic.PAYMENTS), question.others());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "hello                             | ALERTS",
            "Ravi yesterday                    | ALERTS", // the search has no days
            "Is Ravi happy with our shop?      | ALERTS",
            "Refund Ravi                       | ALERTS",
            "rice below 100                    | PRODUCTS",
            "rice 5 kg                         | PRODUCTS"})
    void moreThanANameIsNoSearch(String text, AdminTopic topic) {
        found(AdminTopic.ALERTS, 0.5);

        assertEquals(topic, ask(text, null, null).topic());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "products          | PRODUCTS",
            "Prodcts ?         | PRODUCTS",
            "and products?     | PRODUCTS",
            "delivery          | DELIVERY",
            "best products     | BEST_SELLERS"})
    void onlyTheWordProductsShowsTheProducts(String text, AdminTopic topic) {
        found(AdminTopic.BEST_SELLERS, 0.8);

        assertEquals(topic, ask(text, null, AdminTopic.ORDERS).topic());
    }

    @Test
    void aTypingMistakeInATopicIsNoName() {
        found(AdminTopic.ORDERS, 0.8);

        AdminQuestion question = ask("Show the oders of Ravi", null, null);

        assertEquals("Ravi", question.word());
        verify(topicFinder).find("Show the orders of Ravi");
        assertEquals("10023", ask("Where is oder 10023?", null, null).word());
        assertEquals("oders@example.com", ask("oders@example.com", null, null).word());
        assertEquals("cinnamon stick", ask("cinnamon sticks", null, null).word());
    }

    @Test
    void aClearTopicIsNoSearch() {
        found(AdminTopic.STOCK, 0.8);

        assertEquals(AdminTopic.STOCK, ask("rice stock", null, null).topic());
    }

    @Test
    void afterASearchOnlyANewNameContinues() {
        found(AdminTopic.ALERTS, 0.5);

        assertEquals(AdminTopic.SEARCH, ask("And milk?", null, AdminTopic.SEARCH).topic());
        assertEquals(AdminTopic.STOCK, ask("And milk?", null, AdminTopic.STOCK).topic());
        assertEquals(AdminTopic.PRODUCTS, ask("And below 100?", null, AdminTopic.SEARCH).topic());
        assertFalse(ask("And last month?", null, AdminTopic.SEARCH).sure());
    }

    @Test
    void theNumberOfStarsIsUsed() {
        found(AdminTopic.REVIEWS, 0.8);

        assertNull(ask("Show me 2 star reviews", null, null).unusedNumber());
        assertEquals("3", ask("Show reviews below 3 stars", null, null).unusedNumber());
    }

    @Test
    void theAdminChoosesTheTopic() {
        AdminQuestion question = ask("Has Ravi Kumar paid?", AdminTopic.PAYMENTS, null);

        assertEquals(AdminTopic.PAYMENTS, question.topic());
        assertEquals("Ravi Kumar", question.word());
        verifyNoInteractions(topicFinder);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "How do I create a coupon?          | true",
            "Where can I change the price?      | true",
            "Please delete all orders           | true",
            "can you block this customer        | true",
            "How do customers find us?          | false",
            "Which orders are cancelled?        | false"})
    void knowsWhoWantsToChangeSomething(String text, boolean isHowTo) {
        found(AdminTopic.ORDERS, 0.8);

        assertEquals(isHowTo, ask(text, null, null).howTo());
    }

    private AdminQuestion ask(String text, AdminTopic chosenTopic, AdminTopic earlierTopic) {
        return service.understand(text, chosenTopic, earlierTopic, TODAY);
    }

    private void found(AdminTopic best, double similarity) {
        when(topicFinder.find(anyString())).thenReturn(List.of(new FoundTopic(best, similarity),
                new FoundTopic(AdminTopic.OTHER, similarity - 0.05),
                new FoundTopic(AdminTopic.PAYMENTS, similarity - 0.1), new FoundTopic(AdminTopic.TODO, similarity - 0.15),
                new FoundTopic(AdminTopic.STOCK, similarity - 0.3)));
    }
}
