package com.shop.payment.application;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The payments that Elasticsearch must get again. It is the same idea as the outbox pattern: the row is saved in the same
 * transaction as the change. So no change is lost, also when Elasticsearch is down for a day.
 */
@Service
public class SearchQueue {

    public record Entry(long id, long paymentId) {
    }

    private final JdbcClient jdbcClient;

    public SearchQueue(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void add(Long paymentId) {
        jdbcClient.sql("insert into payment_search_queue (payment_id) values (?)").param(paymentId).update();
    }

    /** The name or the email changed, or the account was deleted. */
    public void addAllOfCustomer(String customerId) {
        jdbcClient.sql("insert into payment_search_queue (payment_id) select id from payments where customer_id = ?")
                .param(customerId).update();
    }

    /**
     * READ_COMMITTED: normally MySQL locks all rows that it copies in this way, and nobody could pay while it runs.
     * We delete the old rows first, because every payment comes again anyway.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void addAll() {
        jdbcClient.sql("delete from payment_search_queue").update();
        jdbcClient.sql("insert into payment_search_queue (payment_id) select id from payments").update();
    }

    /** The newest ones first. While millions of old payments wait, a new payment is still found after a second. */
    public List<Entry> findNext(int limit) {
        return jdbcClient.sql("select id, payment_id from payment_search_queue order by id desc limit ?")
                .param(limit).query(Entry.class).list();
    }

    public void delete(List<Entry> entries) {
        jdbcClient.sql("delete from payment_search_queue where id in (:ids)")
                .param("ids", entries.stream().map(Entry::id).toList()).update();
    }
}
