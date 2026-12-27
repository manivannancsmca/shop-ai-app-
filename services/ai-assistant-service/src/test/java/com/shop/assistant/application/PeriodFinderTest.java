package com.shop.assistant.application;

import com.shop.assistant.application.PeriodFinder.Period;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PeriodFinderTest {

    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 27);

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "sales today                         | 2026-12-27 | 2026-12-27",
            "How many orders came in yesterday?  | 2026-12-26 | 2026-12-26",
            "deliveries tomorrow                 | 2026-12-28 | 2026-12-28",
            "Sales of the last 7 days            | 2026-12-21 | 2026-12-27",
            "in the last 2 weeks                 | 2026-12-14 | 2026-12-27",
            "How much did we sell last week?     | 2026-12-14 | 2026-12-20",
            "this week                           | 2026-12-21 | 2026-12-27",
            "And last month?                     | 2026-11-01 | 2026-11-30",
            "How is business this month?         | 2026-12-01 | 2026-12-27",
            "last year                           | 2025-01-01 | 2025-12-31",
            "What was the revenue in November?   | 2026-11-01 | 2026-11-30",
            "revenue in nov 2025                 | 2025-11-01 | 2025-11-30",
            "sales since October                 | 2026-10-01 | 2026-12-27",
            "sales in December                   | 2026-12-01 | 2026-12-27",
            "sales in May                        | 2026-05-01 | 2026-05-31",
            "sales on 24 December                | 2026-12-24 | 2026-12-24",
            "sales on December 24th, 2025        | 2025-12-24 | 2025-12-24",
            "What did we sell on Friday?         | 2026-12-25 | 2026-12-25",
            "sales in 2025                       | 2025-01-01 | 2025-12-31"})
    void findsTheDays(String question, LocalDate from, LocalDate to) {
        assertEquals(new Period(from, to), PeriodFinder.find(question, SUNDAY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"What is sold out?", "What may I change?", "Find the customer Mary", "sales on 31 February"})
    void findsNoDays(String question) {
        assertNull(PeriodFinder.find(question, SUNDAY));
    }

    @Test
    void inJanuaryAMonthNameMeansTheYearBefore() {
        Period period = PeriodFinder.find("sales in November", LocalDate.of(2027, 1, 5));

        assertEquals(new Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)), period);
    }
}
