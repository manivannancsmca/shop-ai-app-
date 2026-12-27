package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.OrderWords;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
     * mobile, city, PIN code and products. Without a choice of the admin, the newest order comes first.
     * @param status null means every status
     * @param options the days, the prices and the order of the list. Of a very common word, it sorts only the newest 1000 orders
     */
    @Transactional(readOnly = true)
    public Result search(String text, OrderStatus status, ListOptions options, int page, int size) {
        List<Long> ids = findIds(text.strip(), status, options);
        int total = Math.min(ids.size(), MAX_RESULTS);
        List<Order> orders = options.sort() == null
                ? findNewest(ids, page, size, total)
                : findSorted(ids.subList(0, total), options, page, size);
        orders.forEach(order -> { // JPA loads lists only when we use them
            order.getItems().size();
            order.getHistory().size();
        });
        return new Result(orders, total, ids.size() > MAX_RESULTS);
    }

    private List<Order> findNewest(List<Long> ids, int page, int size, int total) {
        int from = (int) Math.min((long) page * size, total);
        return orderRepository.findByIdInOrderByIdDesc(ids.subList(from, Math.min(from + size, total)));
    }

    /** The database sorts, because we know only the ids here. */
    private List<Order> findSorted(List<Long> ids, ListOptions options, int page, int size) {
        Sort sort = options.toSort(Sort.unsorted(), "id", ShippingService.SORT_COLUMNS);
        return orderRepository.findByIdIn(ids, PageRequest.of(page, size, sort)).getContent();
    }

    private List<Long> findIds(String text, OrderStatus status, ListOptions options) {
        Matcher number = ORDER_NUMBER.matcher(text);
        if (number.matches()) {
            Order order = orderRepository.findById(Long.valueOf(number.group(1))).orElse(null);
            if (order != null) {
                boolean fits = (status == null || order.getStatus() == status)
                        && options.contains(order.getPlacedAt()) && options.containsPrice(order.getTotal());
                return fits ? List.of(order.getId()) : List.of();
            }
        }
        int limit = MAX_RESULTS + 1; // one more, so we know if there are more
        List<Long> ids = orderFinder.findByTrackingNumber(text, status, options, limit);
        List<String> words = OrderWords.split(text);
        if (!ids.isEmpty() || words.isEmpty()) {
            return ids;
        }
        return orderFinder.findByWords(words, status, options, limit);
    }
}
