package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The search on the page "Payments". It asks Elasticsearch first. If it does not answer, or if payments are
 * still missing there, we search in MySQL: that finds order numbers and references, but no names.
 */
@Service
public class PaymentSearchService {

    private static final Logger log = LoggerFactory.getLogger(PaymentSearchService.class);
    private static final Duration PAUSE = Duration.ofSeconds(30);
    private static final int MAX_ROWS = 10_000; // Elasticsearch does not go further than this

    private final PaymentFinder paymentFinder;
    private final AdminPaymentService adminPaymentService;
    private final PaymentRepository paymentRepository;
    private final PaymentIndexService paymentIndexService;
    private volatile Instant pauseUntil = Instant.MIN; // volatile: all threads see the new value at once

    public PaymentSearchService(PaymentFinder paymentFinder, AdminPaymentService adminPaymentService,
                                PaymentRepository paymentRepository, PaymentIndexService paymentIndexService) {
        this.paymentFinder = paymentFinder;
        this.adminPaymentService = adminPaymentService;
        this.paymentRepository = paymentRepository;
        this.paymentIndexService = paymentIndexService;
    }

    public PaymentSearchResult search(PaymentFilter filter, int page, int size) {
        boolean isTooFar = (page + 1L) * size > MAX_ROWS;
        if (isTooFar && filter.text().isEmpty()) {
            return searchInMySql(filter, page, size); // slow, but the admin can go to the last page
        }
        if (isTooFar) {
            return new PaymentSearchResult(List.of(), List.of(), MAX_ROWS, true, false, false);
        }
        return searchOrBackup(
                () -> toResult(filter, paymentFinder.find(filter, page, size)),
                () -> searchInMySql(filter, page, size));
    }

    public PaymentSums sum(PaymentFilter filter) {
        return searchOrBackup(
                () -> paymentFinder.sum(filter),
                () -> adminPaymentService.sumPayments(
                        filter.text(), filter.status(), filter.customerId(), null, filter.options()));
    }

    private <T> T searchOrBackup(Supplier<T> search, Supplier<T> backup) {
        if (Instant.now().isBefore(pauseUntil) || !paymentIndexService.isReady()) {
            return backup.get();
        }
        try {
            return search.get();
        } catch (DataAccessException exception) {
            pauseUntil = Instant.now().plus(PAUSE);
            log.warn("For {} seconds we search the payments in MySQL. Is Elasticsearch running? Problem: {}",
                    PAUSE.toSeconds(), exception.getMessage());
            return backup.get();
        }
    }

    /** Elasticsearch says which payments. We read them from MySQL, so the money and the status are never old. */
    private PaymentSearchResult toResult(PaymentFilter filter, PaymentFinder.Found found) {
        List<PaymentDocument> documents = found.hits().stream().map(SearchHit::getContent).toList();
        Map<Long, Payment> payments = paymentRepository.findAllById(documents.stream().map(PaymentDocument::id).toList())
                .stream().collect(Collectors.toMap(Payment::getId, Function.identity()));
        List<Customer> customers = documents.stream()
                .filter(document -> document.customerName() != null)
                .map(document -> new Customer(
                        document.customerId(), document.customerEmail(), document.customerName()))
                .distinct()
                .toList();

        long total = found.hits().getTotalHits();
        boolean hasMore = total > MAX_ROWS && !filter.text().isEmpty();
        return new PaymentSearchResult(
                documents.stream().map(document -> payments.get(document.id())).filter(Objects::nonNull).toList(),
                customers, hasMore ? MAX_ROWS : total, hasMore, found.similar(), false);
    }

    private PaymentSearchResult searchInMySql(PaymentFilter filter, int page, int size) {
        Page<Payment> found = adminPaymentService.listPayments(
                filter.text(), filter.status(), filter.customerId(), null, filter.options(), page, size);
        boolean isSimple = !filter.text().isEmpty(); // without a text, the result is the same
        return new PaymentSearchResult(found.getContent(), List.of(), found.getTotalElements(), false, false, isSimple);
    }
}
