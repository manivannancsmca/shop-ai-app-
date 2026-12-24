package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.PreparedOrder;
import com.shop.assistant.domain.Product;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * "I want to buy two of these". We prepare the order, and the website shows it with a button.
 * There is no model here: it is about money, so our code finds the product and the quantity.
 */
@Service
public class OrderPreparer {

    private final CommerceClient commerceClient;
    private final ChatRepository chatRepository;

    public OrderPreparer(CommerceClient commerceClient, ChatRepository chatRepository) {
        this.commerceClient = commerceClient;
        this.chatRepository = chatRepository;
    }

    /** Returns null if we do not know the product, for example "I want to buy headphones". Then we search. */
    public Answer prepare(Customer customer, String chatId, BuyQuestion question) {
        List<Product> products = findNamedProducts(customer, question.question());
        if (products.isEmpty() && question.meansLastProduct()) {
            products = findLastProducts(customer, chatId);
        }
        if (products.isEmpty()) {
            return null;
        }
        if (products.size() > 1) {
            return Answer.withProducts(BuyQuestion.WHICH_ONE, products);
        }

        Product product = products.getFirst();
        PreparedOrder order = commerceClient.prepareOrder(
                customer.token(), product.id(), question.getQuantity(product.name()));
        if (order.problem() != null) {
            return Answer.withProducts(order.problem(), products);
        }
        return Answer.withPreparedOrder("I prepared this order. Please check it. "
                + "Nothing is ordered until you click the button.", order.quoteId());
    }

    private List<Product> findNamedProducts(Customer customer, String question) {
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

    /** The products of the last answer with product cards. We load them again, because the stock changes. */
    private List<Product> findLastProducts(Customer customer, String chatId) {
        return chatRepository.findLastProducts(customer.id(), chatId).stream()
                .flatMap(name -> commerceClient.findProducts(customer.token(), name, null, null).stream()
                        .filter(product -> product.name().equals(name)).limit(1))
                .toList();
    }
}
