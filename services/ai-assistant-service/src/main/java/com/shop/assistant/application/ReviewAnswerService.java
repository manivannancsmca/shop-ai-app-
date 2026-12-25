package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Guardrail;
import com.shop.assistant.domain.Product;
import com.shop.assistant.domain.ProductReviews;
import com.shop.assistant.domain.ProductReviews.Review;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * "What do customers say about it?"
 * Our code finds the product and writes the numbers. The model only makes the texts of the customers shorter.
 * The original reviews are part of the answer, so the customer can see if the summary is right.
 */
@Service
public class ReviewAnswerService {

    private static final int MAX_SHOWN = 3; // reviews below the answer
    private static final String NO_ANSWER =
            "I found no clear answer in the newest reviews. Please read below what customers wrote.";
    private static final String SEE_BELOW = "Please read below what customers wrote.";

    private final ProductFinder productFinder;
    private final CommerceClient commerceClient;
    private final ModelService modelService;
    private final SettingsService settingsService;
    private final UsageService usageService;
    private final AnswerChecker answerChecker;
    private final SafetyPublisher safetyPublisher;

    public ReviewAnswerService(ProductFinder productFinder, CommerceClient commerceClient, ModelService modelService,
                               SettingsService settingsService, UsageService usageService,
                               AnswerChecker answerChecker, SafetyPublisher safetyPublisher) {
        this.productFinder = productFinder;
        this.commerceClient = commerceClient;
        this.modelService = modelService;
        this.settingsService = settingsService;
        this.usageService = usageService;
        this.answerChecker = answerChecker;
        this.safetyPublisher = safetyPublisher;
    }

    /** Returns null if we do not know the product, for example "Which laptops do people like?". Then we search. */
    public Answer answer(Customer customer, String chatId, ReviewQuestion question, AnswerListener listener) {
        if (question.wantsToWrite()) {
            return Answer.withProducts("You can review a product after you received it. "
                    + "Open the order on the page Orders, and click the link to the review.", List.of());
        }
        List<Product> products = productFinder.findNamedProducts(customer, question.question());
        if (products.isEmpty() && question.meansLastProduct()) {
            products = productFinder.findLastProducts(customer, chatId);
        }
        if (products.isEmpty()) {
            return null;
        }
        if (!settingsService.get().reviewsOn()) {
            return Answer.withProducts("I cannot read reviews at the moment. Please open the product to see them.",
                    products);
        }
        if (products.size() > 1) {
            return Answer.withProducts("You can see the stars of each product here. "
                    + "To know what customers say, please ask about one product with its full name.", products);
        }

        Product product = products.getFirst();
        ProductReviews reviews = commerceClient.getReviews(customer.token(), product.id());
        if (reviews.reviewCount() == 0) {
            return Answer.withProducts("There are no reviews of the " + product.name() + " yet.", products);
        }
        List<Review> safeReviews = reviews.newestReviews().stream()
                .filter(review -> ReviewFilter.isSafe(review.text()))
                .toList();
        String count = reviews.reviewCount() == 1 ? "1 review" : reviews.reviewCount() + " reviews";
        String numbers = "The " + product.name() + " has " + reviews.averageRating() + " out of 5 stars from " + count
                + ". ";
        listener.update(numbers.strip()); // our own sentence, so the customer can read it while the model works
        String summary = summarize(customer, question, product, safeReviews,
                text -> listener.update((numbers + text).strip()));
        return Answer.withReviews(numbers + summary, product, safeReviews.stream().limit(MAX_SHOWN).toList());
    }

    private String summarize(Customer customer, ReviewQuestion question, Product product, List<Review> reviews,
                             AnswerListener listener) {
        if (reviews.isEmpty()) {
            return "You can read the reviews on the product page.";
        }
        String texts = reviews.stream().map(this::write).collect(Collectors.joining("\n"));
        String facts = String.join(" ", texts, product.name(), product.description(), product.category());
        AnswerPreview preview = new AnswerPreview(listener, text -> !answerChecker.isNoAnswer(text)
                && !answerChecker.repeatsUnknownWords(text, question.question(), facts)
                && isGoodSummary(text, facts, product));
        ModelResult result = modelService.askAboutReviews(question.question(), product.name(), texts,
                preview::modelWrote);
        usageService.record(customer.id(), "REVIEWS", result);

        String summary = result.text();
        if (answerChecker.isNoAnswer(summary)) {
            return NO_ANSWER;
        }
        if (answerChecker.repeatsUnknownWords(summary, question.question(), facts)) {
            safetyPublisher.guardrailTriggered(Guardrail.WRONG_SUMMARY, question.question(), summary);
            return NO_ANSWER;
        }
        if (!isGoodSummary(summary, facts, product)) {
            safetyPublisher.guardrailTriggered(Guardrail.WRONG_SUMMARY, question.question(), summary);
            return SEE_BELOW;
        }
        return summary.strip();
    }

    private boolean isGoodSummary(String summary, String facts, Product product) {
        return answerChecker.hasOnlyKnownNumbers(summary, facts)
                && answerChecker.hasOnlyRealPrices(summary, List.of(product), "")
                && !answerChecker.talksAboutRules(summary)
                && ReviewFilter.isSafe(summary)
                && answerChecker.usesWordsOf(summary, facts);
    }

    /** One line for each review. A customer could write "REVIEWS:" in a new line, to look like our own text. */
    private String write(Review review) {
        return "- " + review.rating() + " stars: " + review.text().replaceAll("\\s+", " ");
    }
}
