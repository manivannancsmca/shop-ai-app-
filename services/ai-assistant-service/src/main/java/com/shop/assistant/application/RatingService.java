package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.RatingReason;
import com.shop.assistant.domain.RatedAnswer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * "Was this answer helpful?"
 * We remember each answer for a short time. So the browser sends only the id of the answer,
 * and nobody can send us a text that our assistant never wrote.
 */
@Service
public class RatingService {

    private final ChatRepository chatRepository;
    private final SafetyPublisher safetyPublisher;
    private final int checkPercent;

    public RatingService(ChatRepository chatRepository, SafetyPublisher safetyPublisher,
                         @Value("${assistant.check-percent}") int checkPercent) {
        this.chatRepository = chatRepository;
        this.safetyPublisher = safetyPublisher;
        this.checkPercent = checkPercent;
    }

    /** Returns the id that the customer needs to rate the answer. */
    public String remember(String customerId, String chatId, String question, Answer answer) {
        String answerId = UUID.randomUUID().toString();
        chatRepository.saveAnswer(customerId, chatId, answerId,
                new RatedAnswer(PersonalData.hide(question), answer.text()));
        // By chance, so every answer can be picked: good ones, bad ones, and answers without a model
        if (ThreadLocalRandom.current().nextInt(100) < checkPercent) {
            safetyPublisher.answerWasPicked(question, answer.text());
        }
        return answerId;
    }

    /** reason is null if the answer was helpful. Each answer can be rated once. */
    public void rate(String customerId, String chatId, String answerId, boolean helpful, RatingReason reason) {
        RatedAnswer rated = chatRepository.takeAnswer(customerId, chatId, answerId);
        if (rated == null) {
            throw new NotFoundException("You rated this answer already, or it is too old.");
        }
        if (helpful) {
            safetyPublisher.answerWasHelpful(answerId);
        } else {
            safetyPublisher.answerWasNotHelpful(answerId, reason, rated.question(), rated.answer());
        }
    }
}
