package com.shop.governance.domain;

import com.shop.events.GuardrailEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** A check of the assistant stopped a question or an answer. */
@Entity
@Table(name = "guardrail_blocks")
public class GuardrailBlock {

    @Id
    private String eventId;

    private Instant occurredAt;
    private String guardrail;
    private String question;
    private String blockedAnswer;

    /** The words for the search of the admin, see SearchText. */
    private byte[] searchText;

    protected GuardrailBlock() {
        // JPA needs an empty constructor
    }

    public GuardrailBlock(GuardrailEvent event) {
        this.eventId = event.getEventId();
        this.occurredAt = event.getOccurredAt();
        this.guardrail = event.getGuardrail();
        this.question = event.getQuestion();
        this.blockedAnswer = event.getBlockedAnswer();
        this.searchText = SearchText.of(question, blockedAnswer);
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

    public String getGuardrail() {
        return guardrail;
    }

    public String getQuestion() {
        return question;
    }

    public String getBlockedAnswer() {
        return blockedAnswer;
    }
}
