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
    private final ProductFinder productFinder;
    private final SettingsService settingsService;

    public OrderPreparer(CommerceClient commerceClient, ProductFinder productFinder,
                         SettingsService settingsService) {
        this.commerceClient = commerceClient;
        this.productFinder = productFinder;
        this.settingsService = settingsService;
    }

    /** Returns null if we do not know the product, for example "I want to buy headphones". Then we search. */
    public Answer prepare(Customer customer, String chatId, BuyQuestion question) {
        List<Product> products = productFinder.findNamedProducts(customer, question.question());
        if (products.isEmpty() && question.meansLastProduct()) {
            products = productFinder.findLastProducts(customer, chatId);
        }
        if (products.isEmpty()) {
            return null;
        }
        if (!settingsService.get().buyingOn()) {
            return Answer.withProducts("I cannot prepare orders at the moment. Please open the product and add it to your cart.",
                    products);
        }
        if (customer.isGuest()) {
            return Answer.withProducts("Add what you like to your cart here. Then please sign in to order.", products);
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
}
