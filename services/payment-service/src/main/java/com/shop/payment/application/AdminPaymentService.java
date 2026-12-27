package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import com.shop.payment.domain.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The payments and refunds of all customers, for the admin area. */
@Service
public class AdminPaymentService {

    /** "KD-10001" or "10001". Not more digits, because the id is a long. */
    private static final Pattern ORDER_NUMBER = Pattern.compile("(?:KD-?)?([0-9]{1,18})", Pattern.CASE_INSENSITIVE);

    /** A month starts at midnight in India, not in London. */
    private static final ZoneId SHOP_TIME = ZoneId.of("Asia/Kolkata");

    /** The money of these payments arrived. Some of it can be back at the customer now. */
    static final List<PaymentStatus> MONEY_ARRIVED =
            List.of(PaymentStatus.SUCCEEDED, PaymentStatus.REFUND_PENDING, PaymentStatus.REFUNDED);

    /** PaymentDocument has the same names, so PaymentFinder can use them too. */
    static final String[] SORT_COLUMNS = {"orderId", "startedAt", "amount", "status"};

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;

    public AdminPaymentService(PaymentRepository paymentRepository, RefundRepository refundRepository) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
    }

    /**
     * A filter that is null is not used. Usually the newest order comes first.
     * @param text an order number, or the beginning of a payment reference. Empty finds every payment
     */
    public Page<Payment> listPayments(String text, PaymentStatus status, String customerId, Long orderId,
                                      ListOptions options, int page, int size) {
        String search = text.strip();
        Sort sort = options.toSort(Sort.by("orderId").descending(), "orderId", SORT_COLUMNS);
        return paymentRepository.search(status, customerId, orderId, findReferenceStart(search), findOrderNumber(search),
                options.start(), options.end(), options.minPrice(), options.maxPrice(), PageRequest.of(page, size, sort));
    }

    /** The sums of all payments that listPayments finds, on all pages. */
    public PaymentSums sumPayments(String text, PaymentStatus status, String customerId, Long orderId,
                                   ListOptions options) {
        String search = text.strip();
        String referenceStart = findReferenceStart(search);
        Long number = findOrderNumber(search);

        BigDecimal paid = paymentRepository.sumAmounts(
                MONEY_ARRIVED, status, customerId, orderId, referenceStart, number,
                options.start(), options.end(), options.minPrice(), options.maxPrice());
        // A cancelled order: the whole payment is back. Returned products: each one has its own refund
        BigDecimal cancelledOrders = paymentRepository.sumAmounts(
                List.of(PaymentStatus.REFUNDED), status, customerId, orderId, referenceStart, number,
                options.start(), options.end(), options.minPrice(), options.maxPrice());
        BigDecimal returnedProducts = refundRepository.sumAmounts(
                RefundStatus.DONE, status, customerId, orderId, referenceStart, number,
                options.start(), options.end(), options.minPrice(), options.maxPrice());
        return new PaymentSums(paid, cancelledOrders.add(returnedProducts));
    }

    /** Null if the admin searches for nothing. */
    private String findReferenceStart(String search) {
        return search.isEmpty() ? null : escape(search) + "%";
    }

    /**
     * All paid orders of one month, for the bookkeeping.
     * We do not save when the money arrived, so we use the time when the customer opened the payment page.
     */
    public List<Payment> listPaid(YearMonth month) {
        return paymentRepository.findStartedBetween(MONEY_ARRIVED, startOf(month), startOf(month.plusMonths(1)));
    }

    static Instant startOf(YearMonth month) {
        return month.atDay(1).atStartOfDay(SHOP_TIME).toInstant();
    }

    /** Null if the text is not an order number. */
    static Long findOrderNumber(String text) {
        Matcher number = ORDER_NUMBER.matcher(text);
        return number.matches() ? Long.valueOf(number.group(1)) : null;
    }

    /** "%" and "_" have a special meaning in "like". With "!" before them, they are normal letters. */
    static String escape(String text) {
        return text.replaceAll("[!%_]", "!$0");
    }

    /** One query for the whole page, and not one query for each payment. */
    public List<Refund> listRefunds(List<Payment> payments) {
        return refundRepository.findByPaymentInOrderById(payments);
    }
}
