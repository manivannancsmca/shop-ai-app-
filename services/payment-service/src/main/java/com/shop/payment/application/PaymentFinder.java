package com.shop.payment.application;

import co.elastic.clients.elasticsearch._types.aggregations.Aggregation;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import com.shop.payment.domain.PaymentDocument;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchAggregations;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Searches the payments in Elasticsearch. It only reads. */
@Service
public class PaymentFinder {

    public record Found(SearchHits<PaymentDocument> hits, boolean similar) {
    }

    /** "KD-100", "kd100" or "KD 100": the beginning of an order number, and nothing else. */
    private static final Pattern KD_NUMBER = Pattern.compile("KD[- ]?([0-9]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern HAS_DIGIT = Pattern.compile(".*[0-9].*");

    private final ElasticsearchOperations elasticsearch;

    public PaymentFinder(ElasticsearchOperations elasticsearch) {
        this.elasticsearch = elasticsearch;
    }

    /** Usually the payment with exactly this order number is the first one. Then comes the newest order. */
    public Found find(PaymentFilter filter, int page, int size) {
        Sort usual = Sort.by(Sort.Order.desc("_score"), Sort.Order.desc("orderId"));
        Sort sort = filter.options().toSort(usual, "orderId", AdminPaymentService.SORT_COLUMNS);
        return search(filter, () -> NativeQuery.builder().withPageable(PageRequest.of(page, size, sort)));
    }

    /** The sums of all payments that "find" finds, on all pages. */
    public PaymentSums sum(PaymentFilter filter) {
        SearchHits<PaymentDocument> hits = search(filter, () -> NativeQuery.builder()
                .withMaxResults(0) // we need only the sums, and no payments
                .withAggregation("paid", Aggregation.of(a -> a.sum(s -> s.field("paid"))))
                .withAggregation("refunded", Aggregation.of(a -> a.sum(s -> s.field("refunded"))))).hits();
        return new PaymentSums(readSum(hits, "paid"), readSum(hits, "refunded"));
    }

    /** First the words as they are. Only if nothing has them, we also accept typing mistakes. */
    private Found search(PaymentFilter filter, Supplier<NativeQueryBuilder> start) {
        SearchHits<PaymentDocument> hits = run(start.get(), filter, false);
        if (hits.getTotalHits() > 0 || !canHaveTypingMistake(filter.text())) {
            return new Found(hits, false);
        }
        SearchHits<PaymentDocument> similar = run(start.get(), filter, true);
        return new Found(similar, similar.getTotalHits() > 0);
    }

    /** KD-10012 and KD-10013 are both real orders. If we guessed here, the admin could open the wrong payment. */
    static boolean canHaveTypingMistake(String text) {
        return text.length() >= 3 && !HAS_DIGIT.matcher(text).matches();
    }

    private SearchHits<PaymentDocument> run(NativeQueryBuilder query, PaymentFilter filter, boolean withMistakes) {
        query.withTrackTotalHits(true) // normally Elasticsearch stops counting at 10,000
                .withQuery(q -> q.bool(b -> withMistakes ? similarWords(b, filter) : words(b, filter)));
        return elasticsearch.search(query.build(), PaymentDocument.class);
    }

    /** Operator.And: every word must be there, so a second word makes the list shorter. */
    private BoolQuery.Builder words(BoolQuery.Builder bool, PaymentFilter filter) {
        chooseTab(bool, filter);
        String text = filter.text();
        if (text.isEmpty()) {
            return bool;
        }
        Matcher kdNumber = KD_NUMBER.matcher(text);
        boolean isOrderNumber = kdNumber.matches();
        String field = isOrderNumber ? "orderNumber" : "allWords";
        String words = isOrderNumber ? kdNumber.group(1) : text;
        bool.filter(f -> f.match(m -> m.field(field).query(words).operator(Operator.And)));

        // "filter" gives no points and "should" does. So the exact order comes before KD-100010
        Long number = AdminPaymentService.findOrderNumber(words);
        if (number != null) {
            bool.should(s -> s.term(t -> t.field("orderId").value(number)));
        }
        return bool;
    }

    /** AUTO:4,8 = no mistake in a word with 1 to 3 letters, one mistake from 4 letters, two mistakes from 8 letters. */
    private BoolQuery.Builder similarWords(BoolQuery.Builder bool, PaymentFilter filter) {
        chooseTab(bool, filter);
        return bool.filter(f -> f.match(m -> m.field("customerWords").query(filter.text())
                .operator(Operator.And).fuzziness("AUTO:4,8")));
    }

    /** The status, the customer, the days and the prices. */
    private void chooseTab(BoolQuery.Builder bool, PaymentFilter filter) {
        if (filter.status() != null) {
            bool.filter(f -> f.term(t -> t.field("status").value(filter.status().name())));
        }
        if (filter.customerId() != null) {
            bool.filter(f -> f.term(t -> t.field("customerId").value(filter.customerId())));
        }
        Instant start = filter.options().start();
        if (start != null) {
            bool.filter(f -> f.range(r -> r.number(n -> n.field("startedAt").gte((double) start.toEpochMilli()))));
        }
        Instant end = filter.options().end();
        if (end != null) {
            bool.filter(f -> f.range(r -> r.number(n -> n.field("startedAt").lt((double) end.toEpochMilli()))));
        }
        BigDecimal min = filter.options().minPrice();
        if (min != null) {
            bool.filter(f -> f.range(r -> r.number(n -> n.field("amount").gte((double) PaymentIndexService.toUnits(min)))));
        }
        BigDecimal max = filter.options().maxPrice();
        if (max != null) {
            bool.filter(f -> f.range(r -> r.number(n -> n.field("amount").lte((double) PaymentIndexService.toUnits(max)))));
        }
    }

    private BigDecimal readSum(SearchHits<PaymentDocument> hits, String name) {
        ElasticsearchAggregations sums = (ElasticsearchAggregations) hits.getAggregations();
        Double sum = sums.get(name).aggregation().getAggregate().sum().value();
        return PaymentIndexService.toAmount(sum == null ? 0 : sum.longValue());
    }
}
