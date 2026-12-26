package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderQuestionTest {

    @Test
    void knowsAQuestionAboutTheStatus() {
        assertTrue(OrderQuestion.find("Where is my order?", List.of()).asksWhere());
        assertTrue(OrderQuestion.find("Where's my parcel?", List.of()).asksWhere());
        assertFalse(OrderQuestion.find("Is my parcel insured?", List.of()).asksWhere());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Where is my order?", "Where's the parcel?", "Show my last orders", "What is my tracking number?",
            "How much did I pay for KD-10016?",
            "What did I order last week?", "Has KD-10001 been shipped?", "kd-10001", "When will my package come?"})
    void isAboutOrders(String question) {
        assertNotNull(OrderQuestion.find(question, List.of()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Where is my oder?", "Where is my ordr?", "where's my parsel", "Show my oders",
            "Did I oder milk?", "Where is my pakage?", "What is my traking number?"})
    void understandsTypingMistakes(String question) {
        assertNotNull(OrderQuestion.find(question, List.of()));
    }

    @Test
    void theModelGetsTheRightWord() {
        OrderQuestion question = OrderQuestion.find("Where is my oder?", List.of());

        assertEquals("Where is my order?", question.question());
        assertTrue(question.onlyNewest());
        assertTrue(OrderQuestion.find("Show my oders", List.of()).asksForList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Can I retrun my oder?", "Is there a border on my plate?", "How long does delivry take?",
            "Can I return my order?", "How do I cancel my order?", "How fast do you pack my order after the payment?", "What does delivery cost?",
            "What happens if my parcel is damaged?", "I want to order a laptop", "When will it arrive?"})
    void isNotAboutOrders(String question) {
        assertNull(OrderQuestion.find(question, List.of()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Show my orders", "show me my last orders please", "Can you list all my orders?", "My orders"})
    void asksForTheList(String question) {
        assertTrue(OrderQuestion.find(question, List.of()).asksForList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"What did I order?", "Where is my order?", "Where are my orders?", "Show my orders from May",
            "How much did I pay for my orders?", "KD-10001"})
    void asksMoreThanTheList(String question) {
        assertFalse(OrderQuestion.find(question, List.of()).asksForList());
    }

    @Test
    void myOrderMeansTheNewestOne() {
        assertTrue(OrderQuestion.find("Where is my order?", List.of()).onlyNewest());
        assertFalse(OrderQuestion.find("Show my orders", List.of()).onlyNewest());
        assertFalse(OrderQuestion.find("What did I order?", List.of()).onlyNewest());
    }

    @Test
    void aShortQuestionMeansTheOrderOfTheQuestionBefore() {
        List<ChatMessage> chat = List.of(new ChatMessage(true, "Where is KD-10001?"), new ChatMessage(false, "..."));

        assertEquals("KD-10001", OrderQuestion.find("And when will it arrive?", chat).orderNumber());
        assertNull(OrderQuestion.find("Do you have a light laptop?", chat));
    }
}
