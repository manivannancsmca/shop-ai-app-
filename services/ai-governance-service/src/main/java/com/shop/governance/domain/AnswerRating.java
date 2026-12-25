package com.shop.governance.domain;

import com.shop.events.AnswerRatedEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** What a customer thinks about one answer. If it was not helpful, an admin looks at it. */
@Entity
@Table(name = "answer_ratings")
public class AnswerRating {

    @Id
    private String eventId;

    private Instant occurredAt;
    private boolean helpful;
    private String reason;
    private String question;
    private String answer;
    private boolean checked;

    protected AnswerRating() {
        // JPA needs an empty constructor
    }

    public AnswerRating(AnswerRatedEvent event) {
        this.eventId = event.getEventId();
        this.occurredAt = event.getOccurredAt();
        this.helpful = event.getHelpful();
        this.reason = event.getReason();
        this.question = event.getQuestion();
        this.answer = event.getAnswer();
        this.checked = event.getHelpful(); // nobody needs to look at a good answer
    }

    /** Two admins can click at the same time. The result is the same, so this needs no version. */
    public void check() {
        this.checked = true;
    }

    public String getEventId() {
        return eventId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getReason() {
        return reason;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public boolean isChecked() {
        return checked;
    }
}
