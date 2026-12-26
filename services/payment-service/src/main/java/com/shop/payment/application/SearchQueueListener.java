package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.Refund;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostUpdate;
import org.springframework.stereotype.Component;

/** Hibernate calls this after each change of a payment or a refund. So nobody can forget to update the search. */
@Component
public class SearchQueueListener {

    private final SearchQueue searchQueue;

    public SearchQueueListener(SearchQueue searchQueue) {
        this.searchQueue = searchQueue;
    }

    @PostPersist
    @PostUpdate
    public void changed(Object entity) {
        if (entity instanceof Payment payment) {
            searchQueue.add(payment.getId());
        } else if (entity instanceof Refund refund) {
            searchQueue.add(refund.getPayment().getId());
        }
    }
}
