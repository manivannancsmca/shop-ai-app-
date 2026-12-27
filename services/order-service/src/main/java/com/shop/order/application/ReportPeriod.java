package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** The days of a report. Both days are included. */
final class ReportPeriod {

    private static final int LONGEST_REPORT = 366; // days

    private ReportPeriod() {
    }

    /** Returns the number of days. */
    static long check(LocalDate from, LocalDate to) {
        long length = ChronoUnit.DAYS.between(from, to) + 1;
        if (length < 1 || length > LONGEST_REPORT) {
            throw new BusinessRuleException("WRONG_PERIOD",
                    "Choose a first and a last day, with at most " + LONGEST_REPORT + " days.");
        }
        return length;
    }
}
