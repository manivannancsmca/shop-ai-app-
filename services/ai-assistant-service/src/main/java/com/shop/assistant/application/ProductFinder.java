package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/** Finds the product that the customer means, without the model. */
@Component
public class ProductFinder {

    private static final Pattern LAST_PRODUCT = Pattern.compile(
            "\\b(it|this|these|them|they|that)\\b", Pattern.CASE_INSENSITIVE);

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

    /** "How much is it?" Empty if the question does not say "it". */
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
