package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.ChatMessage;
import com.shop.assistant.domain.Evidence;
import com.shop.assistant.domain.Order;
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
    private final CommerceClient commerceClient;
    private final ProductFinder productFinder;
    private final OrderPreparer orderPreparer;
    private final ReviewAnswerService reviewAnswerService;
    private final KnowledgeService knowledgeService;
    private final ChatRepository chatRepository;
    private final AllowanceService allowanceService;
    private final SettingsService settingsService;
    private final UsageService usageService;
    private final AnswerChecker answerChecker;

    public AssistantService(ModelService modelService, CommerceClient commerceClient,
                            ProductFinder productFinder, OrderPreparer orderPreparer,
                            ReviewAnswerService reviewAnswerService,
                            KnowledgeService knowledgeService,
                            ChatRepository chatRepository, AllowanceService allowanceService,
                            SettingsService settingsService, UsageService usageService,
                            AnswerChecker answerChecker) {
        this.modelService = modelService;
        this.commerceClient = commerceClient;
        this.productFinder = productFinder;
        this.orderPreparer = orderPreparer;
        this.reviewAnswerService = reviewAnswerService;
        this.knowledgeService = knowledgeService;
        this.chatRepository = chatRepository;
        this.allowanceService = allowanceService;
        this.settingsService = settingsService;
        this.usageService = usageService;
        this.answerChecker = answerChecker;
    }

    public Answer ask(Customer customer, String chatId, String text) {
        String customerId = customer.id();
        settingsService.checkIsOn();
        allowanceService.check(customerId);
        if (!freePlaces.tryAcquire()) {
            throw new LimitReachedException("ASSISTANT_BUSY", "Ask Kadai is busy. Please try again in a minute.");
        }
        try {
            String question = PersonalData.hide(text);
            List<ChatMessage> oldMessages = chatRepository.find(customerId, chatId);

            // Our code decides which kind of question it is, not the model
            Answer answer = null;
            BuyQuestion buyQuestion = BuyQuestion.find(question, oldMessages);
            if (buyQuestion != null) {
                answer = orderPreparer.prepare(customer, chatId, buyQuestion);
            }
            OrderQuestion orderQuestion = OrderQuestion.find(question, oldMessages);
            if (answer == null && orderQuestion != null) {
                answer = answerFromOrders(customer, orderQuestion);
            }
            ReviewQuestion reviewQuestion = ReviewQuestion.find(question, oldMessages);
            if (answer == null && reviewQuestion != null) {
                answer = reviewAnswerService.answer(customer, chatId, reviewQuestion);
            }
            if (answer == null) {
                answer = answerFromRulesOrProducts(customer, chatId, oldMessages, question);
            }
            chatRepository.add(customerId, chatId, question, answer.text());
            if (!answer.products().isEmpty()) {
                chatRepository.saveLastProducts(customerId, chatId,
                        answer.products().stream().map(Product::name).toList());
            }
            return answer;
        } finally {
            freePlaces.release();
        }
    }

    /** "Where is my order?" Returns null if the orders do not answer the question. */
    private Answer answerFromOrders(Customer customer, OrderQuestion question) {
        if (!settingsService.get().ordersOn()) {
            return Answer.withOrders("I cannot look at orders at the moment. Please open the page Orders.", List.of());
        }
        List<Order> found = commerceClient.getMyOrders(customer.token(), question.orderNumber());
        if (found.isEmpty()) {
            return Answer.withOrders(question.orderNumber() == null
                    ? "You have no orders yet."
                    : "I cannot find the order " + question.orderNumber() + " in your account.", found);
        }
        if (found.size() > 1 && !question.onlyNewest()) {
            // In our tests the model forgot orders when it got several. A list needs no model
            return Answer.withOrders("Here are your last orders. Open one to see everything about it.", found);
        }
        if (question.asksForList()) {
            // In our tests the model did not know what to say, because this is not a real question
            return Answer.withOrders("Here is your order. Open it to see everything about it.", found);
        }
        Order order = found.getFirst();
        String orderText = OrderTexts.write(order);
        ModelResult result = modelService.askAboutOrders(question, orderText);
        usageService.record(customer.id(), "ORDERS", result);

        String text = result.text();
        if (answerChecker.isNoAnswer(text) && question.orderNumber() == null) {
            return null; // perhaps our rules help, for example for "Is my parcel insured?"
        }
        if (answerChecker.isNoAnswer(text) || !answerChecker.hasOnlyKnownNumbers(text, orderText + " " + question.question())) {
            log.warn("The answer does not fit to the order, so we did not show it: {}", text);
            return Answer.withOrders("Please open your order to see everything about it.", List.of(order));
        }
        return Answer.withOrders(text.strip(), List.of(order));
    }

    private Answer answerFromRulesOrProducts(Customer customer, String chatId, List<ChatMessage> oldMessages,
                                             String question) {
        FoundRules rules = knowledgeService.findRules(question, oldMessages);
        if (!rules.evidence().isEmpty()) {
            Answer answer = answerFromRules(customer.id(), rules);
            if (answer != null) {
                return answer;
            }
        }
        return answerFromProducts(customer, chatId, oldMessages, question, rules);
    }

    /** Delivery, returns, warranty, payment. Returns null if our documents do not answer the question. */
    private Answer answerFromRules(String customerId, FoundRules rules) {
        ModelResult result = modelService.askAboutRules(rules);
        usageService.record(customerId, "RULES", result);

        String text = result.text();
        if (answerChecker.isNoAnswer(text)) {
            return null;
        }
        if (!answerChecker.hasOnlyKnownNumbers(text, rules.allText())) {
            log.warn("The answer had a number that is not in our documents, so we did not show it: {}", text);
            return pleaseReadOurRules(rules);
        }
        return Answer.withSources(text.strip(), toSources(knowledgeService.findSources(text, rules.evidence())));
    }

    private Answer answerFromProducts(Customer customer, String chatId, List<ChatMessage> oldMessages, String question,
                                      FoundRules rules) {
        List<Product> meant = productFinder.findMeantProducts(customer, chatId, question);
        ProductTools tools = new ProductTools(commerceClient, customer.token(), question, meant);
        ModelResult result = modelService.askAboutProducts(oldMessages, question, tools);
        usageService.record(customer.id(), "PRODUCTS", result);

        String text = result.text();
        List<Product> found = tools.getFound();
        if (text == null || text.isBlank()) {
            return safeAnswer(found);
        }
        if (!answerChecker.hasOnlyRealPrices(text, found, question)
                || !answerChecker.hasOnlyRealRatings(text, found, question)) {
            log.warn("The answer had a price or a rating that is not real, so we did not show it: {}", text);
            return safeAnswer(found);
        }
        if (answerChecker.talksAboutRules(text)) {
            log.warn("The answer had a rule that is not from our documents, so we did not show it: {}", text);
            return pleaseReadOurRules(rules);
        }
        List<Product> denied = answerChecker.findDenied(text, found);
        if (!denied.isEmpty()) {
            log.warn("The answer said that we do not have a product that we found, so we did not show it: {}", text);
            String names = String.join(" and the ", denied.stream().map(Product::name).toList());
            return Answer.withProducts("We have the " + names + (denied.size() == 1
                    ? ". Its card shows the price and the stock."
                    : ". The cards show the prices and the stock."), denied);
        }
        // Cards only for the products in the text. The search can find more than the model recommends
        List<Product> named = found.stream()
                .filter(product -> text.toLowerCase().contains(product.name().toLowerCase()))
                .toList();
        if (named.isEmpty() && !found.isEmpty() && !answerChecker.saysNo(text)) {
            log.warn("The answer names no product that we found, so we did not show it: {}", text);
            return safeAnswer(found);
        }
        return Answer.withProducts(text.strip(), named);
    }

    /** If something is wrong with the answer, we show our own sentence and the products with the real prices. */
    private Answer safeAnswer(List<Product> found) {
        String text = found.isEmpty()
                ? "Sorry, I am not sure about this. Please ask in another way, or use the search."
                : "These products could fit. Please check the details on the product page.";
        return Answer.withProducts(text, found);
    }

    /** With the two best parts of our documents, if we found some. */
    private Answer pleaseReadOurRules(FoundRules rules) {
        return Answer.withSources("I am not sure about this. Please read our rules on the page Help.",
                toSources(rules.evidence().stream().limit(2).toList()));
    }

    private List<Source> toSources(List<Evidence> evidence) {
        return evidence.stream().map(Source::from).toList();
    }

    public void deleteChat(String customerId, String chatId) {
        chatRepository.delete(customerId, chatId);
    }
}
