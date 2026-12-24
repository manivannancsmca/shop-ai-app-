package com.shop.governance.application;

import com.shop.governance.domain.AiUsage;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** The database adds the numbers. We do not load thousands of rows into Java for that. */
public interface AiUsageRepository extends JpaRepository<AiUsage, String> {

    @Query("select coalesce(sum(u.cost), 0) from AiUsage u where u.usageDay = :day")
    BigDecimal getCostOf(LocalDate day);

    @Query("""
            select new com.shop.governance.application.UsageSum(
                cast(u.usageDay as string), count(u), sum(u.inputTokens), sum(u.outputTokens), sum(u.cost))
            from AiUsage u where u.usageDay >= :firstDay
            group by u.usageDay order by u.usageDay desc""")
    List<UsageSum> sumByDay(LocalDate firstDay);

    @Query("""
            select new com.shop.governance.application.UsageSum(
                u.feature, count(u), sum(u.inputTokens), sum(u.outputTokens), sum(u.cost))
            from AiUsage u where u.usageDay >= :firstDay
            group by u.feature order by sum(u.cost) desc, count(u) desc""")
    List<UsageSum> sumByFeature(LocalDate firstDay);

    @Query("""
            select new com.shop.governance.application.UsageSum(
                u.model, count(u), sum(u.inputTokens), sum(u.outputTokens), sum(u.cost))
            from AiUsage u where u.usageDay >= :firstDay
            group by u.model order by sum(u.cost) desc, count(u) desc""")
    List<UsageSum> sumByModel(LocalDate firstDay);

    @Query("""
            select new com.shop.governance.application.UsageSum(
                u.customerId, count(u), sum(u.inputTokens), sum(u.outputTokens), sum(u.cost))
            from AiUsage u where u.usageDay >= :firstDay
            group by u.customerId order by sum(u.inputTokens + u.outputTokens) desc""")
    List<UsageSum> sumByCustomer(LocalDate firstDay, Limit limit);
}
