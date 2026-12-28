package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/** Finds the product that the customer means, without the model. */
@Component
public class ProductFinder {

    private static final Pattern LAST_PRODUCT = Pattern.compile(
            "\\b(it|this|these|them|they|that|(?:the|one|a|each) pack)\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern DO_YOU_HAVE = Pattern.compile("\\bdo you (have|sell)\\b", Pattern.CASE_INSENSITIVE);

    private final CommerceClient commerceClient;
    private final ChatRepository chatRepository;

    public ProductFinder(CommerceClient commerceClient, ChatRepository chatRepository) {
        this.commerceClient = commerceClient;
        this.chatRepository = chatRepository;
    }

    /** The products whose full name is in the question. */
    public List<Product> findNamedProducts(Customer customer, String question) {
        String text = question.toLowerCase();
        List<Product> named = commerceClient.findProducts(customer.token(), question, null, null).stream()
                .filter(product -> text.contains(product.name().toLowerCase()))
                .toList();
        // "Drift mouse Pro" has the name "Drift mouse" inside. Take only the longer one
        return named.stream()
                .filter(product -> named.stream().noneMatch(other -> other != product
                        && other.name().toLowerCase().contains(product.name().toLowerCase())))
                .toList();
    }

    /** "How much is the milk?" The full name is best, because "fresh milk" also has a word of "Fresh Tomatoes". */
    public List<Product> findAskedProducts(Customer customer, String question) {
        List<Product> named = findNamedProducts(customer, question);
        if (!named.isEmpty()) {
            return named;
        }
        return commerceClient.findProducts(customer.token(), question, null, null).stream()
                .filter(product -> ProductWords.hasWordOf(product, question))
                .toList();
    }

    /** Only products that we can sell now. category can be null. */
    public List<Product> findInStock(Customer customer, String words, String category) {
        return commerceClient.findProducts(customer.token(), words, category, null).stream()
                .filter(product -> product.available() > 0)
                .toList();
    }

    static boolean asksIfWeHave(String question) {
        return DO_YOU_HAVE.matcher(question).find();
    }

    /** "Do you sell fish?" Our help texts have the word "fish" too, but they do not know what we sell. */
    public boolean asksForOurProduct(Customer customer, String question) {
        return asksIfWeHave(question)
                && commerceClient.findProducts(customer.token(), question, null, null).stream()
                .anyMatch(product -> ProductWords.hasWordOf(product, question));
    }

    /** A wish, and we know a product for it. A price limit is enough: no help text knows what costs under 100 rupees. */
    public boolean isWishForOurProduct(Customer customer, String chatId, String question) {
        return WishQuestion.matches(question)
                && (PriceLimit.find(question) != null
                || commerceClient.findProducts(customer.token(), question, null, null).stream()
                .anyMatch(product -> ProductWords.hasWordOf(product, question))
                || !findMeantProducts(customer, chatId, question).isEmpty());
    }

    /** "How much is it?" or "How many are in one pack?" Empty if the question does not say "it". */
    public List<Product> findMeantProducts(Customer customer, String chatId, String question) {
        return LAST_PRODUCT.matcher(question).find() ? findLastProducts(customer, chatId) : List.of();
    }

    /** The products of the last answer with product cards. We load them again, because the stock changes. */
    public List<Product> findLastProducts(Customer customer, String chatId) {
        return chatRepository.findLastProducts(customer.id(), chatId).stream()
                .flatMap(name -> commerceClient.findProducts(customer.token(), name, null, null).stream()
                        .filter(product -> product.name().equals(name)).limit(1))
                .toList();
    }
}
