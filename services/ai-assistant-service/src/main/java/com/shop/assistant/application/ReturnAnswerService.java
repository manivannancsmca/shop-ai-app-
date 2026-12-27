package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Order;
import com.shop.assistant.domain.OrderReturn;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

/**
 * "Where is my return?" The status has one right answer, and it is in our database. So our code writes it,
 * and not the model: a small model could tell the customer that the money is there when it is not.
 */
@Service
public class ReturnAnswerService {

    private static final int MAX_ORDER_CARDS = 3;

    private final CommerceClient commerceClient;
    private final SettingsService settingsService;

    public ReturnAnswerService(CommerceClient commerceClient, SettingsService settingsService) {
        this.commerceClient = commerceClient;
        this.settingsService = settingsService;
    }

    Answer answer(Customer customer, ReturnStatusQuestion question) {
        if (!settingsService.get().ordersOn()) {
            return Answer.withOrders("I cannot look at returns at the moment. Please open the page Orders.", List.of());
        }
        if (customer.isGuest()) {
            return Answer.withSignIn("Please sign in first. Then I can look at your returns.");
        }
        List<OrderReturn> all = commerceClient.getMyReturns(customer.token());
        if (all.isEmpty()) {
            return Answer.withOrders("You have no returns. You can ask for one on the page of a delivered order.", List.of());
        }
        List<OrderReturn> asked = all.stream()
                .filter(found -> question.returnNumber() == null || question.returnNumber().equals(found.returnNumber()))
                .filter(found -> question.orderNumber() == null || question.orderNumber().equals(found.orderNumber()))
                .toList();
        if (asked.isEmpty()) {
            // We only look at the last returns, so we do not say that it does not exist
            return Answer.withOrders("I cannot find this return in your account. "
                    + "Please open the order on the page Orders, there you see its returns.", List.of());
        }
        List<OrderReturn> shown = question.asksForAll() ? asked : chooseImportant(asked);
        String text = shown.stream().map(ReturnAnswerService::write).collect(Collectors.joining("\n"));
        return Answer.withOrders(text, findOrders(customer, shown));
    }

    /** Everything that is not finished. If all are finished, the newest one. */
    private List<OrderReturn> chooseImportant(List<OrderReturn> returns) {
        List<OrderReturn> open = returns.stream().filter(OrderReturn::isOpen).toList();
        return open.isEmpty() ? List.of(returns.getFirst()) : open;
    }

    /** For the cards below the text. A click opens the order, and its page shows everything about the return. */
    private List<Order> findOrders(Customer customer, List<OrderReturn> returns) {
        return returns.stream()
                .map(OrderReturn::orderNumber)
                .distinct()
                .limit(MAX_ORDER_CARDS)
                .flatMap(orderNumber -> commerceClient.getMyOrders(customer.token(), orderNumber).stream())
                .toList();
    }

    private static String write(OrderReturn found) {
        String name = "Your return " + found.returnNumber() + " (" + found.quantity() + " x " + found.productName() + "): ";
        String money = writeMoney(found.refundAmount());
        return name + switch (found.status()) {
            case "REQUESTED" -> "Our team has not answered yet. Please keep the product until you get our email.";
            case "ACCEPTED" -> found.trackingNumber() == null
                    ? "We accepted it. Write " + found.returnNumber() + " on the box and give it to the courier. "
                            + "When it is here, we send you " + money + "."
                    : "The parcel is on its way to us with " + found.courier() + ", tracking number "
                            + found.trackingNumber() + ". When it is here, we send you " + money + ".";
            case "REFUND_PENDING" -> "The product arrived. We are sending you " + money + ".";
            case "REFUNDED" -> "It is finished. We sent you " + money + ".";
            case "REFUSED" -> "We could not accept it. Our team wrote: " + found.answer();
            default -> "Please open the order to see the status.";
        };
    }

    /** "₹200" and "₹99.50" */
    private static String writeMoney(BigDecimal amount) {
        BigDecimal shortest = amount.stripTrailingZeros();
        return "₹" + (shortest.scale() > 0 ? amount.setScale(2, RoundingMode.HALF_UP) : shortest).toPlainString();
    }
}
