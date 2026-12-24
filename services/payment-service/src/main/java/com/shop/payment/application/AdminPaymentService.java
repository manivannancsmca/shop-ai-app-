package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

/** The payments and refunds of all customers, for the admin area. */
@Service
public class AdminPaymentService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;

    public AdminPaymentService(PaymentRepository paymentRepository, RefundRepository refundRepository) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
    }

    /** A filter that is null is not used. */
    public Page<Payment> listPayments(PaymentStatus status, String customerId, Long orderId, int page, int size) {
        return paymentRepository.search(status, customerId, orderId,
                PageRequest.of(page, size, Sort.by("orderId").descending()));
    }

    /** One query for the whole page, and not one query for each payment. */
    public List<Refund> listRefunds(List<Payment> payments) {
        return refundRepository.findByPaymentInOrderById(payments);
    }
}
