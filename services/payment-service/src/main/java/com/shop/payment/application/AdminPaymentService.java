package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The payments and refunds of all customers, for the admin area. */
@Service
public class AdminPaymentService {

    /** "KD-10001" or "10001". Not more digits, because the id is a long. */
    private static final Pattern ORDER_NUMBER = Pattern.compile("(?:KD-?)?([0-9]{1,18})", Pattern.CASE_INSENSITIVE);

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;

    public AdminPaymentService(PaymentRepository paymentRepository, RefundRepository refundRepository) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
    }

    /**
     * A filter that is null is not used.
     * @param text an order number, or the beginning of a payment reference. Empty finds every payment
     */
    public Page<Payment> listPayments(String text, PaymentStatus status, String customerId, Long orderId,
                                      int page, int size) {
        String search = text.strip();
        String referenceStart = search.isEmpty() ? null : escape(search) + "%";
        return paymentRepository.search(status, customerId, orderId, referenceStart, findOrderNumber(search),
                PageRequest.of(page, size, Sort.by("orderId").descending()));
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
