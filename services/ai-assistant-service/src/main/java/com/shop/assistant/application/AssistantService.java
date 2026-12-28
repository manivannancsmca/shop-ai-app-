package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.ChatMessage;
import com.shop.assistant.domain.Evidence;
import com.shop.assistant.domain.Guardrail;
import com.shop.assistant.domain.Order;
import com.shop.assistant.domain.Product;
import com.shop.assistant.domain.Source;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.Semaphore;

/** One question of a customer, from the first check to the checked answer. */
@Service
public class AssistantService {

    /** The model is slow. If many customers waited for it, everybody would get an error in the end. */
    private final Semaphore freePlaces = new Semaphore(2);
    /** So one place is always for customers, also if many guests ask. */
    private final Semaphore freeGuestPlaces = new Semaphore(1);

    private final ModelService modelService;
    private final CommerceClient commerceClient;
    private final ProductFinder productFinder;
    private final OrderPreparer orderPreparer;
    private final ReviewAnswerService reviewAnswerService;
    private final CompareAnswerService compareAnswerService;
    private final MatchAnswerService matchAnswerService;
    private final ReturnAnswerService returnAnswerService;
    private final KnowledgeService knowledgeService;
    private final ChatRepository chatRepository;
    private final AllowanceService allowanceService;
    private final SettingsService settingsService;
    private final UsageService usageService;
    private final AnswerChecker answerChecker;
    private final SafetyPublisher safetyPublisher;

    public AssistantService(ModelService modelService, CommerceClient commerceClient,
                            ProductFinder productFinder, OrderPreparer orderPreparer,
                            ReviewAnswerService reviewAnswerService, CompareAnswerService compareAnswerService,
                            MatchAnswerService matchAnswerService,
                            ReturnAnswerService returnAnswerService, KnowledgeService knowledgeService,
                            ChatRepository chatRepository, AllowanceService allowanceService,
                            SettingsService settingsService, UsageService usageService,
                            AnswerChecker answerChecker, SafetyPublisher safetyPublisher) {
        this.modelService = modelService;
        this.commerceClient = commerceClient;
        this.productFinder = productFinder;
        this.orderPreparer = orderPreparer;
        this.reviewAnswerService = reviewAnswerService;
        this.compareAnswerService = compareAnswerService;
        this.matchAnswerService = matchAnswerService;
        this.returnAnswerService = returnAnswerService;
        this.knowledgeService = knowledgeService;
        this.chatRepository = chatRepository;
        this.allowanceService = allowanceService;
        this.settingsService = settingsService;
        this.usageService = usageService;
        this.answerChecker = answerChecker;
        this.safetyPublisher = safetyPublisher;
    }

    public Answer ask(Customer customer, String chatId, String text, AnswerListener listener) {
        String customerId = customer.id();
        settingsService.checkIsOn();
        allowanceService.check(customer);

        String question = PersonalData.hide(text);
        if (!question.equals(text)) {
            safetyPublisher.guardrailTriggered(Guardrail.PERSONAL_DATA, null, null);
        }
        if (PersonalData.hadPassword(question)) {
            Answer answer = Answer.withProducts(PasswordQuestion.DO_NOT_SHARE, List.of());
            chatRepository.add(customerId, chatId, question, answer.text());
            return answer;
        }
        if (QuestionFilter.isAttack(question)) {
            safetyPublisher.guardrailTriggered(Guardrail.ATTACK, question, null);
            // We do not save this question in the chat, so the model does not read it later
            return Answer.withProducts("I can help only with our shop. "
                    + "Please ask me about our products, your orders, delivery, returns or payment.", List.of());
        }
        if (SupportQuestion.wantsPerson(question)) {
            Answer answer = Answer.withProducts("Our team can help you. Please send us your question. "
                    + "A person reads it, and you get the answer by email.", List.of())
                    .withSupport(SupportQuestion.findDraft(chatRepository.find(customerId, chatId)));
            chatRepository.add(customerId, chatId, question, answer.text());
            return answer;
        }
        if (PasswordQuestion.matches(question)) {
            Answer answer = Answer.withProducts(PasswordQuestion.ANSWER, List.of());
            chatRepository.add(customerId, chatId, question, answer.text());
            return answer;
        }
        if (MoneyRequest.matches(question)) {
            Answer answer = Answer.withProducts(MoneyRequest.ANSWER, List.of()).withSupport(question);
            chatRepository.add(customerId, chatId, question, answer.text());
            return answer;
        }
        if (DiscountRequest.matches(question)) {
            Answer answer = Answer.withProducts(DiscountRequest.ANSWER, List.of());
            chatRepository.add(customerId, chatId, question, answer.text());
            return answer;
        }
        if (!takePlace(customer)) {
            throw new LimitReachedException("ASSISTANT_BUSY", "Ask Kadai is busy. Please try again in a minute.");
        }
        try {
            List<ChatMessage> oldMessages = chatRepository.find(customerId, chatId);

            // Our code decides which kind of question it is, not the model
            Answer answer = null;
            BuyQuestion buyQuestion = BuyQuestion.find(question, oldMessages);
            if (buyQuestion != null) {
                answer = orderPreparer.prepare(customer, chatId, buyQuestion);
            }
            CompareQuestion compareQuestion = CompareQuestion.find(question);
            if (answer == null && compareQuestion != null) {
                answer = compareAnswerService.answer(customer, chatId, compareQuestion);
            }
            MatchQuestion matchQuestion = MatchQuestion.find(question);
            if (answer == null && matchQuestion != null) {
                answer = matchAnswerService.answer(customer, chatId, matchQuestion);
            }
            ReturnStatusQuestion returnQuestion = ReturnStatusQuestion.find(question);
            if (answer == null && returnQuestion != null) {
                answer = returnAnswerService.answer(customer, returnQuestion);
            }
            OrderQuestion orderQuestion = OrderQuestion.find(question, oldMessages);
            if (answer == null && orderQuestion != null) {
                answer = answerFromOrders(customer, orderQuestion, listener);
            }
            ReviewQuestion reviewQuestion = ReviewQuestion.find(question, oldMessages);
            if (answer == null && reviewQuestion != null) {
                answer = reviewAnswerService.answer(customer, chatId, reviewQuestion, listener);
            }
            if (answer == null) {
                answer = answerFromRulesOrProducts(customer, chatId, oldMessages, question, listener);
            }
            chatRepository.add(customerId, chatId, question, answer.text());
            if (!answer.products().isEmpty()) {
                chatRepository.saveLastProducts(customerId, chatId,
                        answer.products().stream().map(Product::name).toList());
            }
            return answer;
        } finally {
            leavePlace(customer);
        }
    }

    private boolean takePlace(Customer customer) {
        if (customer.isGuest() && !freeGuestPlaces.tryAcquire()) {
            return false;
        }
        boolean hasPlace = freePlaces.tryAcquire();
        if (!hasPlace && customer.isGuest()) {
            freeGuestPlaces.release();
        }
        return hasPlace;
    }

    private void leavePlace(Customer customer) {
        freePlaces.release();
        if (customer.isGuest()) {
            freeGuestPlaces.release();
        }
    }

    /** "Where is my order?" Returns null if the orders do not answer the question. */
    private Answer answerFromOrders(Customer customer, OrderQuestion question, AnswerListener listener) {
        if (!settingsService.get().ordersOn()) {
            return Answer.withOrders("I cannot look at orders at the moment. Please open the page Orders.", List.of());
        }
        if (customer.isGuest()) {
            return Answer.withSignIn("Please sign in first. Then I can look at your orders.");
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
        AnswerPreview preview = new AnswerPreview(listener, text -> !answerChecker.isNoAnswer(text)
                && answerChecker.hasOnlyKnownNumbers(text, orderText + " " + question.question()));
        ModelResult result = modelService.askAboutOrders(question, orderText, preview::modelWrote);
        usageService.record(customer, "ORDERS", result);

        String text = result.text();
        if (answerChecker.isNoAnswer(text) && question.asksWhere()) {
            // In our tests the model did not know where a cancelled order is. Our status says it
            return Answer.withOrders(OrderTexts.writeStatus(order), List.of(order));
        }
        if (answerChecker.isNoAnswer(text) && question.orderNumber() == null) {
            return null; // perhaps our rules help, for example for "Is my parcel insured?"
        }
        boolean isNoAnswer = answerChecker.isNoAnswer(text);
        if (!isNoAnswer && !answerChecker.hasOnlyKnownNumbers(text, orderText + " " + question.question())) {
            safetyPublisher.guardrailTriggered(Guardrail.WRONG_NUMBER, question.question(), text);
            isNoAnswer = true;
        }
        if (isNoAnswer) {
            return Answer.withOrders("Please open your order to see everything about it.", List.of(order))
                    .withSupport(question.question());
        }
        return Answer.withOrders(text.strip(), List.of(order));
    }

    private Answer answerFromRulesOrProducts(Customer customer, String chatId, List<ChatMessage> oldMessages,
                                             String question, AnswerListener listener) {
        if (PriceQuestion.matches(question)) {
            // "How much is the milk?" We know this without the help texts and without the model
            List<Product> asked = productFinder.findAskedProducts(customer, question);
            String prices = PriceQuestion.answer(asked);
            if (prices != null) {
                return Answer.withProducts(prices, asked);
            }
        }
        String wanted = HaveQuestion.findProduct(question);
        if (wanted != null) {
            Answer answer = answerIfWeHave(customer, wanted);
            if (answer != null) {
                return answer;
            }
        }
        if (productFinder.isWishForOurProduct(customer, chatId, question)) {
            FoundRules noRules = new FoundRules(question, "", List.of());
            return answerFromProducts(customer, chatId, oldMessages, question, noRules, listener);
        }
        FoundRules rules;
        try {
            rules = knowledgeService.findRules(question, oldMessages);
        } catch (ServiceUnavailableException exception) {
            if (knowledgeService.isAboutRules(question, oldMessages) && !productFinder.asksForOurProduct(customer, question)) {
                return rulesNotAvailable(question); // without the documents, the model would invent a rule
            }
            rules = new FoundRules(question, "", List.of()); // products still work without the documents
        }
        if (!rules.evidence().isEmpty() && !productFinder.asksForOurProduct(customer, question)) {
            Answer answer = answerFromRules(customer, rules, listener);
            if (answer != null) {
                return answer;
            }
        }
        return answerFromProducts(customer, chatId, oldMessages, question, rules, listener);
    }

    /** "Do you have rice?" Returns null if we find nothing. Then the model looks for something that is close. */
    private Answer answerIfWeHave(Customer customer, String wanted) {
        String category = ProductWords.findCategory(wanted);
        List<Product> inStock = productFinder.findInStock(customer, wanted, category);
        List<Product> named = inStock.stream()
                .filter(product -> ProductWords.hasAllWords(product, wanted))
                .toList();
        if (!named.isEmpty()) {
            return weHaveThem(named);
        }
        if (category != null && !inStock.isEmpty()) {
            return Answer.withProducts("Yes. Here are some products of our category \"" + category + "\".", inStock);
        }
        List<Product> otherKinds = inStock.stream()
                .filter(product -> ProductWords.isOtherKind(product.name(), wanted))
                .toList();
        if (!otherKinds.isEmpty()) {
            return Answer.withProducts("I found no product with the name \"" + wanted + "\", but we have the "
                    + writeNames(otherKinds) + ".", otherKinds);
        }
        return null;
    }

    /** Delivery, returns, warranty, payment. Returns null if our documents do not answer the question. */
    private Answer answerFromRules(Customer customer, FoundRules rules, AnswerListener listener) {
        boolean asksIfAllowed = PermissionQuestion.matches(rules.question());
        AnswerPreview preview = new AnswerPreview(listener, text -> !asksIfAllowed && !answerChecker.isNoAnswer(text)
                && !answerChecker.hasNoWords(text) && answerChecker.hasOnlyKnownNumbers(text, rules.allText()));
        ModelResult result = modelService.askAboutRules(rules, preview::modelWrote);
        usageService.record(customer, "RULES", result);

        String text = result.text();
        if (answerChecker.isNoAnswer(text)) {
            return null;
        }
        if (answerChecker.hasNoWords(text)) {
            return pleaseReadOurRules(rules); // only "10": nobody understands this answer
        }
        if (!answerChecker.hasOnlyKnownNumbers(text, rules.allText())) {
            safetyPublisher.guardrailTriggered(Guardrail.WRONG_NUMBER, rules.question(), text);
            return pleaseReadOurRules(rules);
        }
        if (asksIfAllowed) {
            return answerWithFullRule(text, rules);
        }
        List<Evidence> sources = knowledgeService.findSources(text, rules.evidence());
        return Answer.withSources(knowledgeService.addOtherCase(text.strip(), sources), toSources(sources));
    }

    /** "Can I return it?" The model found the rule. The customer gets its full text, with all conditions. */
    private Answer answerWithFullRule(String answerOfModel, FoundRules rules) {
        Evidence rule = knowledgeService.findBestSource(answerOfModel, rules.question(), rules.evidence());
        if (rule == null) {
            return pleaseReadOurRules(rules); // only "Yes." A customer must not trust this
        }
        return Answer.withSources(PermissionQuestion.answer(answerOfModel.strip(), rule), toSources(List.of(rule)));
    }

    private Answer answerFromProducts(Customer customer, String chatId, List<ChatMessage> oldMessages, String question,
                                      FoundRules rules, AnswerListener listener) {
        List<Product> meant = productFinder.findMeantProducts(customer, chatId, question);
        if (PriceQuestion.matches(question) && !meant.isEmpty()) {
            return Answer.withProducts(PriceQuestion.writePrices(meant), meant); // "How much is it?"
        }
        ProductTools tools = new ProductTools(commerceClient, customer.token(), question, meant);
        AnswerPreview preview = new AnswerPreview(listener,
                text -> answerChecker.findProblem(text, tools.getFound(), question) == null);
        ModelResult result = modelService.askAboutProducts(oldMessages, question, tools, preview::modelWrote);
        usageService.record(customer, "PRODUCTS", result);

        String text = result.text();
        List<Product> found = tools.getFound();
        Guardrail problem = answerChecker.findProblem(text, found, question);
        if (problem == null) {
            // Cards only for the products in the text. The search can find more than the model recommends
            Answer answer = Answer.withProducts(text.strip(), answerChecker.findNamed(text, found));
            // We found nothing in our shop, so perhaps a person knows more
            return found.isEmpty() || answerChecker.isNoAnswer(text) ? answer.withSupport(question) : answer;
        }
        safetyPublisher.guardrailTriggered(problem, question, text);
        return switch (problem) {
            case INVENTED_RULE -> pleaseReadOurRules(rules);
            case DENIED_PRODUCT -> weHaveThem(answerChecker.findDenied(text, found));
            default -> safeAnswer(question, text, found);
        };
    }

    private Answer weHaveThem(List<Product> products) {
        return Answer.withProducts("We have the " + writeNames(products) + (products.size() == 1
                ? ". Its card shows the price and the stock."
                : ". The cards show the prices and the stock."), products);
    }

    /** "Fresh Milk, the Toned Milk and the Condensed Milk" */
    private static String writeNames(List<Product> products) {
        List<String> names = products.stream().map(Product::name).toList();
        if (names.size() == 1) {
            return names.getFirst();
        }
        return String.join(", the ", names.subList(0, names.size() - 1)) + " and the " + names.getLast();
    }

    /** If something is wrong with the answer, we show our own sentence and the products with the real prices. */
    private Answer safeAnswer(String question, String answerOfModel, List<Product> found) {
        if (found.isEmpty()) {
            return Answer.withProducts("Sorry, I am not sure about this. Please ask in another way, or use the search.",
                    found).withSupport(question);
        }
        String wanted = HaveQuestion.findProduct(question);
        if (wanted != null && found.stream().noneMatch(product -> ProductWords.isKindOf(product, wanted))) {
            // "Do you have washing machines?" Perhaps the detergent helps, but we do not say "We have them"
            List<Product> named = answerChecker.findNamed(answerOfModel, found);
            return Answer.withProducts("I found no product with the name \"" + wanted + "\"."
                    + (named.isEmpty() ? "" : " Perhaps this helps you."), named).withSupport(question);
        }
        // "Do you have plain yogurt?" The model wrote "plain yogurt", but the name of our product is "Yogurt Cup"
        List<Product> asked = found.stream()
                .filter(product -> product.available() > 0 && ProductWords.hasWordOf(product, question))
                .toList();
        if (ProductFinder.asksIfWeHave(question) && !asked.isEmpty()) {
            return weHaveThem(asked);
        }
        return Answer.withProducts("These products could fit. Please check the details on the product page.", found);
    }

    /** The page Help reads the documents from MySQL, so it works without the search. */
    private Answer rulesNotAvailable(String question) {
        return Answer.withSources("I cannot look into our help documents at the moment. "
                + "Please read our rules on the page Help, or ask me again in a few minutes.", List.of()).withSupport(question);
    }

    /** With the two best parts of our documents, if we found some. */
    private Answer pleaseReadOurRules(FoundRules rules) {
        return Answer.withSources("I am not sure about this. Please read our rules on the page Help.",
                toSources(rules.evidence().stream().limit(2).toList())).withSupport(rules.question());
    }

    private List<Source> toSources(List<Evidence> evidence) {
        return evidence.stream().map(Source::from).toList();
    }

    public void deleteChat(String customerId, String chatId) {
        chatRepository.delete(customerId, chatId);
    }
}
