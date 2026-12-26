package com.shop.productcommand.infrastructure;

import com.shop.productcommand.application.Found;
import com.shop.productcommand.application.ListOptions;
import com.shop.productcommand.application.ReviewFinder;
import com.shop.productcommand.domain.ReviewStatus;
import com.shop.productcommand.infrastructure.WordIndex.Filter;
import com.shop.productcommand.infrastructure.WordIndex.Hits;
import com.shop.productcommand.infrastructure.WordIndex.SearchTable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.List;

/** Knows the tables of the reviews. The search itself is in WordIndex. */
@Component
public class MySqlReviewFinder implements ReviewFinder {

    /** A word can be in the review or in its product. */
    private static final SearchTable REVIEWS = new SearchTable("reviews", "id", "id", "updated_at",
            "idx_reviews_newest", "idx_reviews_number", "review_words",
            List.of(new Hits("review_hits", "id"),
                    new Hits("review_product_hits", "product_id")),
            List.of("search_text", "product_text"));

    private final WordIndex wordIndex;
    private final JdbcClient jdbcClient;

    public MySqlReviewFinder(WordIndex wordIndex, JdbcClient jdbcClient) {
        this.wordIndex = wordIndex;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Found<Long> find(String text, ReviewStatus status, ListOptions options, int page, int size) {
        Filter filter = new Filter();
        if (status != null) {
            filter.add("status = ?", "idx_reviews_status_newest", status.name());
        }
        filter.add(options);
        return wordIndex.find(REVIEWS, text, filter, page, size, Long.class);
    }

    @Override
    public void updateReview(Long id, byte[] searchText) {
        update("review_hits", id, searchText);
    }

    @Override
    public void updateProduct(Long id, byte[] searchText) {
        update("review_product_hits", id, searchText);
    }

    private void update(String hitTable, Long id, byte[] searchText) {
        List<Long> oldWords = jdbcClient.sql("select word_id from " + hitTable + " where row_no = ?")
                .param(id).query(Long.class).list();
        jdbcClient.sql("delete from " + hitTable + " where row_no = ?").param(id).update();
        wordIndex.add("review_words", hitTable, id, searchText);
        if (!oldWords.isEmpty()) {
            // The customer removed a text, so its words must not stay either
            jdbcClient.sql("""
                    delete from review_words where id in (:ids)
                      and not exists (select 1 from review_hits h where h.word_id = review_words.id)
                      and not exists (select 1 from review_product_hits h where h.word_id = review_words.id)""")
                    .param("ids", oldWords).update();
        }
    }
}
