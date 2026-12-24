package com.shop.order.application;

import com.shop.order.domain.TrafficSource;
import com.shop.order.domain.VisitStep;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/** Plain SQL and not JPA, because MySQL can add 1 in a single step. So two visits at the same moment both count. */
@Repository
public class VisitRepository {

    /** One line of the table daily_visits, or the sum of some days. */
    public record VisitCount(VisitStep step, TrafficSource source, long total) {
    }

    private final JdbcClient jdbcClient;

    public VisitRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void addOne(LocalDate day, VisitStep step, TrafficSource source) {
        jdbcClient.sql("""
                        INSERT INTO daily_visits (visit_day, step, source, total) VALUES (:day, :step, :source, 1)
                        ON DUPLICATE KEY UPDATE total = total + 1""")
                .param("day", day)
                .param("step", step.name())
                .param("source", source.name())
                .update();
    }

    /** Both days are included. */
    public List<VisitCount> count(LocalDate from, LocalDate to) {
        return jdbcClient.sql("""
                        SELECT step, source, SUM(total) AS total FROM daily_visits
                        WHERE visit_day BETWEEN :from AND :to
                        GROUP BY step, source""")
                .param("from", from)
                .param("to", to)
                .query((row, number) -> new VisitCount(
                        VisitStep.valueOf(row.getString("step")),
                        TrafficSource.valueOf(row.getString("source")),
                        row.getLong("total")))
                .list();
    }
}
