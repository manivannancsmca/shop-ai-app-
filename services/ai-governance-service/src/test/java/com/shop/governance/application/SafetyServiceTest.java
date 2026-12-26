package com.shop.governance.application;

import com.shop.events.AnswerRatedEvent;
import com.shop.governance.domain.AnswerRating;
import com.shop.governance.domain.NotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SafetyServiceTest {

    private final GuardrailBlockRepository blocks = mock(GuardrailBlockRepository.class);
    private final AnswerRatingRepository ratings = mock(AnswerRatingRepository.class);
    private final SafetyService service = new SafetyService(blocks, ratings, mock(SafetyFinder.class));

    @Test
    void onlyABadAnswerWaitsForTheAdmin() {
        assertEquals(false, save(event(false)).isChecked());
        assertEquals(true, save(event(true)).isChecked());
    }

    @Test
    void theSameEventDoesNotRemoveTheMarkOfTheAdmin() {
        when(ratings.existsById("answer-1")).thenReturn(true);

        service.save(event(false));

        verify(ratings, never()).save(any());
    }

    @Test
    void anAdminMarksAnAnswerAsChecked() {
        AnswerRating rating = new AnswerRating(event(false));
        when(ratings.findById("answer-1")).thenReturn(Optional.of(rating));

        service.checkAnswer("answer-1");

        assertTrue(rating.isChecked());
        assertThrows(NotFoundException.class, () -> service.checkAnswer("unknown"));
    }

    private AnswerRating save(AnswerRatedEvent event) {
        AnswerRatingRepository repository = mock(AnswerRatingRepository.class);
        new SafetyService(blocks, repository, mock(SafetyFinder.class)).save(event);
        ArgumentCaptor<AnswerRating> saved = ArgumentCaptor.forClass(AnswerRating.class);
        verify(repository).save(saved.capture());
        return saved.getValue();
    }

    private AnswerRatedEvent event(boolean helpful) {
        return new AnswerRatedEvent("answer-1", "AnswerRated", Instant.now(), helpful, helpful ? "" : "WRONG",
                "Do you have milk?", "No.");
    }
}
