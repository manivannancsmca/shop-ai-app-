package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentDocument;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import com.shop.payment.domain.RefundStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Copies payments to Elasticsearch. It always copies what is in MySQL now, and not what an event says.
 * So it does no harm if the same payment is in the queue twice.
 */
@Service
public class PaymentIndexService {

    private static final Logger log = LoggerFactory.getLogger(PaymentIndexService.class);
    private static final int MANY = 500; // identity-service does not take more names in one call

    private final SearchQueue searchQueue;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final CustomerClient customerClient;
    private final ElasticsearchOperations elasticsearch;
    private volatile boolean ready = false; // volatile: all threads see the new value at once

    public PaymentIndexService(SearchQueue searchQueue, PaymentRepository paymentRepository,
                               RefundRepository refundRepository, CustomerClient customerClient,
                               ElasticsearchOperations elasticsearch) {
        this.searchQueue = searchQueue;
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.customerClient = customerClient;
        this.elasticsearch = elasticsearch;
    }

    /**
     * False after the start, or while a new index gets all payments. Then Elasticsearch would say "nothing found"
     * for a payment that is only not there yet.
     */
    public boolean isReady() {
        return ready;
    }

    /** The first start, or somebody deleted the index: create it, and copy all payments. */
    public void createIndexIfMissing() {
        IndexOperations index = elasticsearch.indexOps(PaymentDocument.class);
        if (!index.exists()) {
            ready = false;
            searchQueue.addAll(); // first the queue: if we stop between these two lines, nothing is missing
            index.createWithMapping();
            log.info("Created the search index for the payments");
        }
    }

    /**
     * No @Transactional: we must not keep a database connection busy while we wait for the other services.
     * If something fails, the rows stay in the queue and we try again.
     * @return true if more payments are waiting
     */
    public boolean copyNext() {
        List<SearchQueue.Entry> entries = searchQueue.findNext(MANY);
        if (!entries.isEmpty()) {
            copy(entries);
        }
        boolean hasMore = entries.size() == MANY;
        if (!hasMore && !ready) {
            // A new document is found only after a "refresh". Elasticsearch does it every second, but we need it now
            elasticsearch.indexOps(PaymentDocument.class).refresh();
            ready = true;
        }
        return hasMore;
    }

    private void copy(List<SearchQueue.Entry> entries) {
        List<Payment> payments = paymentRepository.findAllById(
                entries.stream().map(SearchQueue.Entry::paymentId).distinct().toList());
        List<Refund> refunds = refundRepository.findByPaymentInOrderById(payments);
        Map<String, Customer> customers = customerClient.getCustomers(
                        payments.stream().map(Payment::getCustomerId).distinct().toList())
                .stream().collect(Collectors.toMap(Customer::id, Function.identity()));

        elasticsearch.save(payments.stream()
                .map(payment -> toDocument(payment, refunds, customers.get(payment.getCustomerId())))
                .toList());
        searchQueue.delete(entries); // not before: otherwise a payment is lost when Elasticsearch is down
    }

    /** @param customer null if the account was deleted. Then the old name and email disappear from the search too */
    static PaymentDocument toDocument(Payment payment, List<Refund> allRefunds, Customer customer) {
        BigDecimal paid = AdminPaymentService.MONEY_ARRIVED.contains(payment.getStatus())
                ? payment.getAmount() : BigDecimal.ZERO;
        // A cancelled order: the whole amount. Returned products: each one has its own refund
        BigDecimal refunded = payment.getStatus() == PaymentStatus.REFUNDED ? payment.getAmount() : BigDecimal.ZERO;
        for (Refund refund : allRefunds) {
            if (refund.getPayment().getId().equals(payment.getId()) && refund.getStatus() == RefundStatus.DONE) {
                refunded = refunded.add(refund.getAmount());
            }
        }
        String name = customer == null ? null : customer.fullName();
        String email = customer == null ? null : customer.email();
        String customerWords = customer == null ? "" : name + " " + email;
        String orderNumber = payment.getOrderId().toString();
        Long startedAt = payment.getStartedAt() == null ? null : payment.getStartedAt().toEpochMilli();
        return new PaymentDocument(payment.getId(), payment.getOrderId(), orderNumber,
                Stream.of(orderNumber, payment.getReference(), customerWords).collect(Collectors.joining(" ")),
                customerWords, payment.getCustomerId(), name, email, payment.getStatus().name(),
                startedAt, toUnits(payment.getAmount()), toUnits(paid), toUnits(refunded));
    }

    /** 12.50 rupees = 125000. The database has 4 decimal places, so nothing is lost. */
    static long toUnits(BigDecimal amount) {
        return amount.movePointRight(4).longValueExact();
    }

    static BigDecimal toAmount(long units) {
        return BigDecimal.valueOf(units, 4);
    }
}
