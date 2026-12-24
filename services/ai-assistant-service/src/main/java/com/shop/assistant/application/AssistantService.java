package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.Semaphore;

/** One question of a customer, from the first check to the checked answer. */
@Service
public class AssistantService {

    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);

    /** The model is slow. If many customers waited for it, everybody would get an error in the end. */
    private final Semaphore freePlaces = new Semaphore(2);

    private final ModelService modelService;
    private final ProductClient productClient;
    private final ChatRepository chatRepository;
    private final AllowanceService allowanceService;
    private final AnswerChecker answerChecker;

    public AssistantService(ModelService modelService, ProductClient productClient, ChatRepository chatRepository,
                            AllowanceService allowanceService, AnswerChecker answerChecker) {
        this.modelService = modelService;
        this.productClient = productClient;
        this.chatRepository = chatRepository;
        this.allowanceService = allowanceService;
        this.answerChecker = answerChecker;
    }

    public Answer ask(String customerId, String chatId, String text) {
        allowanceService.check(customerId);
        if (!freePlaces.tryAcquire()) {
            throw new LimitReachedException("ASSISTANT_BUSY", "Ask Kadai is busy. Please try again in a minute.");
        }
        try {
            String question = PersonalData.hide(text);
            ProductTools tools = new ProductTools(productClient, question);

            ModelResult result = modelService.ask(chatRepository.find(customerId, chatId), question, tools);
            allowanceService.addUsedTokens(customerId, result.usedTokens());

            Answer answer = check(result.text(), tools.getFound(), question);
            chatRepository.add(customerId, chatId, question, answer.text());
            return answer;
        } finally {
            freePlaces.release();
        }
    }

    /** If something is wrong with the answer, we show our own sentence and the products with the real prices. */
    private Answer check(String text, List<Product> found, String question) {
        if (text == null || text.isBlank()) {
            return safeAnswer(found);
        }
        if (!answerChecker.hasOnlyRealPrices(text, found, question)) {
            log.warn("The answer had a price that is not real, so we did not show it: {}", text);
            return safeAnswer(found);
        }
        // Cards only for the products in the text. The search can find more than the model recommends
        List<Product> named = found.stream()
                .filter(product -> text.toLowerCase().contains(product.name().toLowerCase()))
                .toList();
        return new Answer(text.strip(), named);
    }

    private Answer safeAnswer(List<Product> found) {
        if (found.isEmpty()) {
            return new Answer("Sorry, I am not sure about this. Please ask in another way, or use the search.", found);
        }
        return new Answer("These products could fit. Please check the details on the product page.", found);
    }

    public void deleteChat(String customerId, String chatId) {
        chatRepository.delete(customerId, chatId);
    }
}
