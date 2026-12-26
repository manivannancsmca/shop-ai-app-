package com.shop.governance.application;

import com.shop.events.AnswerPickedEvent;
import com.shop.governance.domain.NotFoundException;
import com.shop.governance.domain.PickedAnswer;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PickedAnswerServiceTest {

    private final PickedAnswerRepository answers = mock(PickedAnswerRepository.class);
    private final PickedAnswerService service = new PickedAnswerService(answers, mock(SafetyFinder.class));

    private final AnswerPickedEvent event = AnswerPickedEvent.newBuilder().setEventId("answer-1")
            .setEventType("AnswerPicked").setOccurredAt(Instant.now()).setQuestion("Do you have milk?")
            .setAnswer("Yes.").build();

    @Test
    void anAdminDecidesAndCanChangeIt() {
        PickedAnswer answer = new PickedAnswer(event);
        when(answers.findById("answer-1")).thenReturn(Optional.of(answer));
        assertNull(answer.getGood());

        service.decide("answer-1", false);
        assertEquals(false, answer.getGood());

        service.decide("answer-1", true);
        assertEquals(true, answer.getGood());
        assertThrows(NotFoundException.class, () -> service.decide("unknown", true));
    }

    @Test
    void theSameEventDoesNotRemoveTheDecision() {
        when(answers.existsById("answer-1")).thenReturn(true);

        service.save(event);

        verify(answers, never()).saveAndFlush(any());
    }
}
