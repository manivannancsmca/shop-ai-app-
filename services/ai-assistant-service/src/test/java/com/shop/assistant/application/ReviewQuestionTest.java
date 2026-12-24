package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewQuestionTest {

    @Test
    void findsQuestionsAboutReviews() {
        assertTrue(find("What do customers say about it?").meansLastProduct());
        assertTrue(find("What do customers say?").meansLastProduct());
        assertTrue(find("Show me the reviews").meansLastProduct());
        assertFalse(find("Reviews of the Drift mouse").meansLastProduct());
        assertNotNull(find("Do people like the Drift mouse?"));
    }

    @Test
    void otherQuestionsAreNotAboutReviews() {
        assertNull(find("Light laptop for college"));
        assertNull(find("Which laptop has the best reviews?")); // this needs a search
    }

    @Test
    void theCustomerWantsToWriteAReview() {
        assertTrue(find("Can I write a review?").wantsToWrite());
        assertTrue(find("How do I change my review?").wantsToWrite());
        assertFalse(find("What do customers write about it?").wantsToWrite());
    }

    @Test
    void aShortQuestionCanContinueTheLastOne() {
        List<ChatMessage> chat = List.of(new ChatMessage(true, "What do customers say about the Drift mouse?"),
                new ChatMessage(false, "Customers say it is small."));

        assertTrue(ReviewQuestion.find("And the battery?", chat).meansLastProduct());
        assertNull(ReviewQuestion.find("And how much is it?", chat));
        assertNull(find("And the battery?"));
    }

    private ReviewQuestion find(String question) {
        return ReviewQuestion.find(question, List.of());
    }
}
