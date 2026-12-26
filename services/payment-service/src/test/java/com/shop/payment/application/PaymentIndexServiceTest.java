package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentDocument;
import com.shop.payment.domain.Refund;
import org.junit.jupiter.api.Test;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentIndexServiceTest {

    private static final Customer PRIYA = new Customer("c1", "priya.k@example.com", "Priya Kumar");

    private final SearchQueue queue = mock(SearchQueue.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final RefundRepository refunds = mock(RefundRepository.class);
    private final CustomerClient customers = mock(CustomerClient.class);
    private final ElasticsearchOperations elasticsearch = mock(ElasticsearchOperations.class);
    private final PaymentIndexService service =
            new PaymentIndexService(queue, payments, refunds, customers, elasticsearch);

    @Test
    void thePaymentIsFoundByNumberReferenceNameAndEmail() {
        Payment payment = paidPayment();

        PaymentDocument document = PaymentIndexService.toDocument(payment, List.of(), PRIYA);

        assertEquals("10001 " + payment.getReference() + " Priya Kumar priya.k@example.com", document.allWords());
        assertEquals("Priya Kumar priya.k@example.com", document.customerWords());
    }

    @Test
    void theNameOfADeletedAccountIsGone() {
        PaymentDocument document = PaymentIndexService.toDocument(paidPayment(), List.of(), null);

        assertNull(document.customerName());
        assertNull(document.customerEmail());
        assertEquals("", document.customerWords());
    }

    @Test
    void onlyMoneyThatArrivedIsPaid() {
        Payment open = new Payment(10001L, "c1", new BigDecimal("499.50"), "INR");
        assertEquals(0, PaymentIndexService.toDocument(open, List.of(), PRIYA).paid());
        assertEquals(4_995_000, PaymentIndexService.toDocument(paidPayment(), List.of(), PRIYA).paid());
    }

    @Test
    void theListCanSortByAmountAndDayOfEveryPayment() {
        Payment payment = paidPayment();
        assertEquals(4_995_000, PaymentIndexService.toDocument(payment, List.of(), PRIYA).amount());
        assertEquals(payment.getStartedAt().toEpochMilli(),
                PaymentIndexService.toDocument(payment, List.of(), PRIYA).startedAt());

        Payment notOpened = new Payment(10001L, "c1", BigDecimal.TEN, "INR");
        assertNull(PaymentIndexService.toDocument(notOpened, List.of(), PRIYA).startedAt());
    }

    @Test
    void aRefundCountsWhenItIsDone() {
        Payment payment = paidPayment();
        Refund done = new Refund(payment, 1L, new BigDecimal("100.25"));
        done.markDone();
        Refund open = new Refund(payment, 2L, new BigDecimal("50"));

        assertEquals(1_002_500, PaymentIndexService.toDocument(payment, List.of(done, open), PRIYA).refunded());
    }

    @Test
    void theQueueKeepsThePaymentIfElasticsearchIsDown() {
        when(queue.findNext(anyInt())).thenReturn(List.of(new SearchQueue.Entry(7, 1)));
        when(payments.findAllById(any())).thenReturn(List.of(paidPayment()));
        when(customers.getCustomers(anyList())).thenReturn(List.of(PRIYA));
        when(elasticsearch.save(any(Iterable.class))).thenThrow(new IllegalStateException("down"));

        assertThrows(IllegalStateException.class, service::copyNext);

        verify(queue, never()).delete(any());
    }

    @Test
    void theSearchIsReadyWhenTheQueueIsEmpty() {
        when(queue.findNext(anyInt())).thenReturn(List.of());
        when(elasticsearch.indexOps(PaymentDocument.class)).thenReturn(mock(IndexOperations.class));

        assertFalse(service.isReady());
        assertFalse(service.copyNext());
        assertTrue(service.isReady());
    }

    @Test
    void aFullRoundMeansThatThereIsMore() {
        when(queue.findNext(anyInt())).thenAnswer(call ->
                Collections.nCopies(call.getArgument(0), new SearchQueue.Entry(7, 1)));
        when(payments.findAllById(any())).thenReturn(List.of(paidPayment()));
        assertTrue(service.copyNext());
        assertFalse(service.isReady());
    }

    private Payment paidPayment() {
        Payment payment = new Payment(10001L, "c1", new BigDecimal("499.50"), "INR");
        ReflectionTestUtils.setField(payment, "id", 1L);
        payment.start();
        payment.succeed();
        return payment;
    }
}
