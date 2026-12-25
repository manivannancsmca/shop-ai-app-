package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupportQuestionTest {

    @ParameterizedTest
    @ValueSource(strings = {"Can I talk to a person?", "I want to speak with your support team", "How can I contact you?",
            "Is there a human support?", "I want to make a complaint", "Let me chat with a real person",
            "What is the number of your customer service?"})
    void theCustomerWantsAPerson(String question) {
        assertTrue(SupportQuestion.wantsPerson(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"What happens if nobody is at home?", "How much rice does one person need?",
            "Does the courier call before he comes?", "Do you have a gift for someone who likes tea?",
            "Show me the reviews of other customers"})
    void otherQuestionsAreNotForOurTeam(String question) {
        assertFalse(SupportQuestion.wantsPerson(question));
    }

    @Test
    void theDraftIsTheLastRealQuestion() {
        List<ChatMessage> chat = List.of(
                new ChatMessage(true, "Do you have milk?"), new ChatMessage(false, "Yes."),
                new ChatMessage(true, "Does it contain lactose?"), new ChatMessage(false, "I do not know."),
                new ChatMessage(true, "Can I talk to a person?"), new ChatMessage(false, "Yes, you can."));

        assertEquals("Does it contain lactose?", SupportQuestion.findDraft(chat));
        assertEquals("", SupportQuestion.findDraft(List.of()));
    }
}
