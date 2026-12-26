package com.shop.productcommand.infrastructure;

import com.shop.productcommand.application.ReviewFinder;
import com.shop.productcommand.domain.ReviewStatus;
import com.shop.productcommand.domain.SearchText;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Counts first, because then we know the fastest way to find the reviews of the page. */
@Component
public class MySqlReviewFinder implements ReviewFinder {

    private static final int MANY_ROWS = 1000;

    private final JdbcClient jdbcClient;

    public MySqlReviewFinder(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Page<Long> find(String text, ReviewStatus status, Pageable page) {
        List<String> rules = new ArrayList<>(List.of("true"));
        List<Object> values = new ArrayList<>();
        for (byte[] value : SearchText.toLikeValues(text)) {
            rules.add("(search_text like ? escape '!' or product_text like ? escape '!')");
            values.add(value);
            values.add(value);
        }
        if (status != null) {
            rules.add("status = ?");
            values.add(status.name());
        }
        // With this index, MySQL would jump to thousands of single rows to read their text. Reading all is faster
        String table = text.isBlank() ? "reviews" : "reviews ignore index (idx_reviews_status)";
        String tableAndRules = table + " where " + String.join(" and ", rules);
        long total = jdbcClient.sql("select count(*) from " + tableAndRules)
                .params(values).query(Long.class).single();
        if (page.getOffset() >= total) {
            return new PageImpl<>(List.of(), page, total);
        }
        // Many rows: we read from the newest row back and soon have enough. Few rows: that would take long, so MySQL
        // finds all of them first and then sorts them. The "+ interval 0 second" stops it from using the index
        String order = total > MANY_ROWS ? "updated_at desc" : "updated_at + interval 0 second desc";
        values.add(page.getPageSize());
        values.add(page.getOffset());
        List<Long> ids = jdbcClient
                .sql("select id from " + tableAndRules + " order by " + order + ", id desc limit ? offset ?")
                .params(values).query(Long.class).list();
        return new PageImpl<>(ids, page, total);
    }
}
