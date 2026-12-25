package com.shop.assistant.infrastructure;

import com.shop.assistant.application.PersonalData;
import com.shop.assistant.application.SafetyPublisher;
import com.shop.assistant.domain.Guardrail;
import com.shop.assistant.domain.RatingReason;
import com.shop.events.AnswerPickedEvent;
import com.shop.events.AnswerRatedEvent;
import com.shop.events.GuardrailEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** An admin reads these texts. So all of them go through clean(), which hides personal data. */
@Component
public class KafkaSafetyPublisher implements SafetyPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaSafetyPublisher.class);

    private static final int MAX_LENGTH = 2000; // the same as in the tables of ai-governance-service

    private final KafkaEventSender eventSender;

    public KafkaSafetyPublisher(KafkaEventSender eventSender) {
        this.eventSender = eventSender;
    }

    @Override
    public void guardrailTriggered(Guardrail guardrail, String question, String blockedAnswer) {
        log.warn("Guardrail {} stopped something. The admin page AI safety shows the text", guardrail);
        String eventId = UUID.randomUUID().toString();
        eventSender.send(eventId, GuardrailEvent.newBuilder()
                .setEventId(eventId)
                .setEventType("GuardrailTriggered")
                .setOccurredAt(Instant.now())
                .setGuardrail(guardrail.name())
                .setQuestion(clean(question))
                .setBlockedAnswer(clean(blockedAnswer))
                .build());
    }

    @Override
    public void answerWasHelpful(String answerId) {
        sendRating(answerId, true, "", "", "");
    }

    @Override
    public void answerWasNotHelpful(String answerId, RatingReason reason, String question, String answer) {
        sendRating(answerId, false, reason.name(), clean(question), clean(answer));
    }

    @Override
    public void answerWasPicked(String question, String answer) {
        String eventId = UUID.randomUUID().toString();
        eventSender.send(eventId, AnswerPickedEvent.newBuilder()
                .setEventId(eventId)
                .setEventType("AnswerPicked")
                .setOccurredAt(Instant.now())
                .setQuestion(clean(question))
                .setAnswer(clean(answer))
                .build());
    }

    private void sendRating(String answerId, boolean helpful, String reason, String question, String answer) {
        eventSender.send(answerId, AnswerRatedEvent.newBuilder()
                .setEventId(answerId)
                .setEventType("AnswerRated")
                .setOccurredAt(Instant.now())
                .setHelpful(helpful)
                .setReason(reason)
                .setQuestion(question)
                .setAnswer(answer)
                .build());
    }

    private String clean(String text) {
        if (text == null) {
            return "";
        }
        String hidden = PersonalData.hideOrderNumbers(PersonalData.hide(text)).strip();
        return hidden.substring(0, Math.min(MAX_LENGTH, hidden.length()));
    }
}
