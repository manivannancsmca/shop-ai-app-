package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Product;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * "What goes well with the rice?" An admin connected the products, so our code can answer without the model.
 * The model would only guess, and a customer could buy something that does not fit.
 */
@Service
public class MatchAnswerService {

    private final ProductFinder productFinder;
    private final CommerceClient commerceClient;

    public MatchAnswerService(ProductFinder productFinder, CommerceClient commerceClient) {
        this.productFinder = productFinder;
        this.commerceClient = commerceClient;
    }

    /** Returns null if we do not know the product, for example "What goes well with a party?". Then we search. */
    public Answer answer(Customer customer, String chatId, MatchQuestion question) {
        List<Product> asked = productFinder.findAskedProducts(customer, question.productText());
        if (asked.isEmpty()) {
            asked = productFinder.findMeantProducts(customer, chatId, question.productText()); // "with it"
        }
        if (asked.isEmpty()) {
            return null;
        }
        Product product = asked.getFirst(); // the search has the best one first
        List<Product> matches = commerceClient.findMatches(customer.token(), product.id());
        if (matches.isEmpty()) {
            return Answer.withProducts("Our team has not chosen products that go well with the " + product.name()
                    + " yet.", List.of());
        }
        return Answer.withProducts("Our team thinks that these go well with the " + product.name() + ": "
                + String.join(", ", matches.stream().map(Product::name).toList()) + ".", matches);
    }
}
