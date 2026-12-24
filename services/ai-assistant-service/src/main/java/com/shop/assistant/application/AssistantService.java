package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.ChatMessage;
import com.shop.assistant.domain.Evidence;
import com.shop.assistant.domain.Product;
import com.shop.assistant.domain.Source;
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
    private final KnowledgeService knowledgeService;
    private final ChatRepository chatRepository;
    private final AllowanceService allowanceService;
    private final AnswerChecker answerChecker;

    public AssistantService(ModelService modelService, ProductClient productClient, KnowledgeService knowledgeService,
                            ChatRepository chatRepository, AllowanceService allowanceService,
                            AnswerChecker answerChecker) {
        this.modelService = modelService;
        this.productClient = productClient;
        this.knowledgeService = knowledgeService;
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
            List<ChatMessage> oldMessages = chatRepository.find(customerId, chatId);

            // Our code decides which kind of question it is, not the model
            FoundRules rules = knowledgeService.findRules(question, oldMessages);
            Answer answer = null;
            if (!rules.evidence().isEmpty()) {
                answer = answerFromRules(customerId, rules);
            }
            if (answer == null) {
                answer = answerFromProducts(customerId, oldMessages, question, rules);
            }
            chatRepository.add(customerId, chatId, question, answer.text());
            return answer;
        } finally {
            freePlaces.release();
        }
    }

    /** Delivery, returns, warranty, payment. Returns null if our documents do not answer the question. */
    private Answer answerFromRules(String customerId, FoundRules rules) {
        ModelResult result = modelService.askAboutRules(rules);
        allowanceService.addUsedTokens(customerId, result.usedTokens());

        String text = result.text();
        if (text == null || text.isBlank() || text.toLowerCase().contains("do not know")) {
            return null;
        }
        if (!answerChecker.hasOnlyKnownNumbers(text, rules)) {
            log.warn("The answer had a number that is not in our documents, so we did not show it: {}", text);
            return pleaseReadOurRules(rules);
        }
        return new Answer(text.strip(), List.of(), toSources(knowledgeService.findSources(text, rules.evidence())));
    }

    private Answer answerFromProducts(String customerId, List<ChatMessage> oldMessages, String question,
                                      FoundRules rules) {
        ProductTools tools = new ProductTools(productClient, question);
        ModelResult result = modelService.askAboutProducts(oldMessages, question, tools);
        allowanceService.addUsedTokens(customerId, result.usedTokens());

        String text = result.text();
        List<Product> found = tools.getFound();
        if (text == null || text.isBlank()) {
            return safeAnswer(found);
        }
        if (!answerChecker.hasOnlyRealPrices(text, found, question)) {
            log.warn("The answer had a price that is not real, so we did not show it: {}", text);
            return safeAnswer(found);
        }
        if (answerChecker.talksAboutRules(text)) {
            log.warn("The answer had a rule that is not from our documents, so we did not show it: {}", text);
            return pleaseReadOurRules(rules);
        }
        // Cards only for the products in the text. The search can find more than the model recommends
        List<Product> named = found.stream()
                .filter(product -> text.toLowerCase().contains(product.name().toLowerCase()))
                .toList();
        return new Answer(text.strip(), named, List.of());
    }

    /** If something is wrong with the answer, we show our own sentence and the products with the real prices. */
    private Answer safeAnswer(List<Product> found) {
        String text = found.isEmpty()
                ? "Sorry, I am not sure about this. Please ask in another way, or use the search."
                : "These products could fit. Please check the details on the product page.";
        return new Answer(text, found, List.of());
    }

    /** With the two best parts of our documents, if we found some. */
    private Answer pleaseReadOurRules(FoundRules rules) {
        return new Answer("I am not sure about this. Please read our rules on the page Help.", List.of(),
                toSources(rules.evidence().stream().limit(2).toList()));
    }

    private List<Source> toSources(List<Evidence> evidence) {
        return evidence.stream().map(Source::from).toList();
    }

    public void deleteChat(String customerId, String chatId) {
        chatRepository.delete(customerId, chatId);
    }
}
