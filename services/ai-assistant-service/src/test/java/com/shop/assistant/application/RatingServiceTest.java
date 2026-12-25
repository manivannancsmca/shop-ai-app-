package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.RatedAnswer;
import com.shop.assistant.domain.RatingReason;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RatingServiceTest {

    private final ChatRepository chats = mock(ChatRepository.class);
    private final SafetyPublisher safety = mock(SafetyPublisher.class);
    private final RatingService service = new RatingService(chats, safety, 0);

    @Test
    void remembersTheQuestionWithoutPersonalData() {
        String id = service.remember("anna", "chat-1", "Write to anna@mail.test", Answer.withProducts("No.", List.of()));

        verify(chats).saveAnswer("anna", "chat-1", id, new RatedAnswer("Write to [email]", "No."));
    }

    @Test
    void someAnswersArePickedForACheck() {
        Answer answer = Answer.withProducts("Yes.", List.of());

        service.remember("anna", "chat-1", "Do you have rice?", answer); // 0 of 100
        verify(safety, never()).answerWasPicked(any(), any());

        new RatingService(chats, safety, 100).remember("anna", "chat-1", "Do you have rice?", answer);
        verify(safety).answerWasPicked("Do you have rice?", "Yes.");
    }

    @Test
    void sendsTheTextOnlyIfTheAnswerWasNotHelpful() {
        when(chats.takeAnswer("anna", "chat-1", "a")).thenReturn(new RatedAnswer("Do you have milk?", "No."));
        when(chats.takeAnswer("anna", "chat-1", "b")).thenReturn(new RatedAnswer("Do you have rice?", "Yes."));

        service.rate("anna", "chat-1", "a", false, RatingReason.WRONG);
        service.rate("anna", "chat-1", "b", true, null);

        verify(safety).answerWasNotHelpful("a", RatingReason.WRONG, "Do you have milk?", "No.");
        verify(safety).answerWasHelpful("b");
    }

    @Test
    void anUnknownAnswerCannotBeRated() {
        assertThrows(NotFoundException.class, () -> service.rate("anna", "chat-1", "x", true, null));

        verifyNoInteractions(safety);
    }
}
