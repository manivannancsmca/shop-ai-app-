package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentSearchServiceTest {

    private static final PaymentFilter PRIYA = new PaymentFilter("priya", null, null, ListOptions.NONE);
    private static final PaymentFilter ALL = new PaymentFilter("", null, null, ListOptions.NONE);

    private final PaymentFinder finder = mock(PaymentFinder.class);
    private final AdminPaymentService mySql = mock(AdminPaymentService.class);
    private final PaymentIndexService index = mock(PaymentIndexService.class);
    private final PaymentSearchService service =
            new PaymentSearchService(finder, mySql, mock(PaymentRepository.class), index);

    @BeforeEach
    void setUp() {
        when(index.isReady()).thenReturn(true);
        when(mySql.listPayments(any(), any(), any(), any(), any(), anyInt(), anyInt())).thenReturn(new PageImpl<>(
                List.of(new Payment(10001L, "c1", BigDecimal.TEN, "INR"))));
    }

    @Test
    void withoutElasticsearchWeSearchInMySqlAndSayIt() {
        when(finder.find(any(), anyInt(), anyInt())).thenThrow(new DataAccessResourceFailureException("down"));

        PaymentSearchResult result = service.search(PRIYA, 0, 20);
        service.search(PRIYA, 0, 20);

        assertTrue(result.simple());
        assertEquals(1, result.payments().size());
        verify(finder, times(1)).find(any(), anyInt(), anyInt()); // not every search waits for the same error
    }

    @Test
    void whilePaymentsAreMissingWeSearchInMySql() {
        when(index.isReady()).thenReturn(false);

        assertTrue(service.search(PRIYA, 0, 20).simple());
        assertFalse(service.search(ALL, 0, 20).simple()); // nothing is missing in this list
        verifyNoInteractions(finder);
    }

    @Test
    void theLastPagesOfAllPaymentsComeFromMySql() {
        assertEquals(1, service.search(ALL, 500, 20).payments().size());
        verifyNoInteractions(finder);
    }

    @Test
    void aSearchStopsAfterTenThousandRows() {
        PaymentSearchResult result = service.search(PRIYA, 500, 20);
        assertTrue(result.hasMore());
        assertEquals(0, result.payments().size());
    }
}
