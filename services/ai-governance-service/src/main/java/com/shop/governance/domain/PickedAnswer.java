package com.shop.governance.domain;

import com.shop.events.AnswerPickedEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** An answer that was picked by chance. An admin reads it and says if it is good. */
@Entity
@Table(name = "picked_answers")
public class PickedAnswer {

    @Id
    private String eventId;

    private Instant occurredAt;
    private String question;
    private String answer;
    private Boolean good; // null until an admin decides

    /** The words for the search of the admin, see SearchText. */
    private byte[] searchText;

    protected PickedAnswer() {
        // JPA needs an empty constructor
    }

    public PickedAnswer(AnswerPickedEvent event) {
        this.eventId = event.getEventId();
        this.occurredAt = event.getOccurredAt();
        this.question = event.getQuestion();
        this.answer = event.getAnswer();
        this.searchText = SearchText.of(question, answer);
    }

    /** An admin can change the decision, for example after a wrong click. */
    public void decide(boolean isGood) {
        this.good = isGood;
    }

    public byte[] getSearchText() {
        return searchText;
    }

    public String getEventId() {
        return eventId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public Boolean getGood() {
        return good;
    }
}
