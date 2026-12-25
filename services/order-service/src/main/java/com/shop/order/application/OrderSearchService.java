package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.OrderWords;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The search in the order list of the admin. */
@Service
public class OrderSearchService {

    /** Nobody reads more. With a limit, the search is fast for every word. */
    static final int MAX_RESULTS = 1000;

    /** "KD-10001" or "10001". Not more digits, because the id is a long. */
    private static final Pattern ORDER_NUMBER = Pattern.compile("(?:KD-?)?([0-9]{1,18})", Pattern.CASE_INSENSITIVE);

    private final OrderFinder orderFinder;
    private final OrderRepository orderRepository;

    public OrderSearchService(OrderFinder orderFinder, OrderRepository orderRepository) {
        this.orderFinder = orderFinder;
        this.orderRepository = orderRepository;
    }

    /** @param total not more than MAX_RESULTS. @param hasMore true: there are more orders than the total */
    public record Result(List<Order> orders, int total, boolean hasMore) {
    }

    /**
     * An order number or a tracking number finds exactly this order. Every other text is searched in the name,
     * mobile, city, PIN code and products. The newest order comes first.
     * @param status null means every status
     */
    @Transactional(readOnly = true)
    public Result search(String text, OrderStatus status, int page, int size) {
        List<Long> ids = findIds(text.strip(), status);
        int total = Math.min(ids.size(), MAX_RESULTS);
        int from = (int) Math.min((long) page * size, total);
        List<Long> idsOfPage = ids.subList(from, Math.min(from + size, total));

        List<Order> orders = orderRepository.findByIdInOrderByIdDesc(idsOfPage);
        orders.forEach(order -> { // JPA loads lists only when we use them
            order.getItems().size();
            order.getHistory().size();
        });
        return new Result(orders, total, ids.size() > MAX_RESULTS);
    }

    private List<Long> findIds(String text, OrderStatus status) {
        Matcher number = ORDER_NUMBER.matcher(text);
        if (number.matches()) {
            Long id = Long.valueOf(number.group(1));
            if (orderRepository.existsById(id)) {
                boolean hasStatus = status == null || orderRepository.existsByIdAndStatus(id, status);
                return hasStatus ? List.of(id) : List.of();
            }
        }
        int limit = MAX_RESULTS + 1; // one more, so we know if there are more
        List<Long> ids = orderFinder.findByTrackingNumber(text, status, limit);
        List<String> words = OrderWords.split(text);
        if (!ids.isEmpty() || words.isEmpty()) {
            return ids;
        }
        return orderFinder.findByWords(words, status, limit);
    }
}
