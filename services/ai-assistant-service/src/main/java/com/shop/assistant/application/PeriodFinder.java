package com.shop.assistant.application;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds the days in a question: "yesterday", "last 7 days", "in November". A model often counts days wrong. */
final class PeriodFinder {

    private static final String MONTHS = "(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?"
            + "|aug(?:ust)?|sept?(?:ember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)";

    private static final Pattern DAY_AND_MONTH = Pattern.compile(
            "\\b(\\d{1,2})(?:st|nd|rd|th)? (?:of )?" + MONTHS + "\\b(?: (\\d{4})\\b)?");
    private static final Pattern MONTH_AND_DAY = Pattern.compile(
            "\\b" + MONTHS + " (\\d{1,2})(?:st|nd|rd|th)?\\b(?:,? (\\d{4})\\b)?");
    private static final Pattern LAST_DAYS = Pattern.compile("\\b(?:last|past) (\\d{1,3}) (day|week|month)s?\\b");
    private static final Pattern MONTH = Pattern.compile("\\b(since )?" + MONTHS + "\\b(?: (\\d{4})\\b)?");
    /** "may" and "march" are normal words too: "Which products may I sell?" */
    private static final Pattern NO_MONTH = Pattern.compile("(?<!\\b(in|of|for|since|last|than|and|this) )\\b(may|march)\\b");
    private static final Pattern WEEKDAY = Pattern.compile(
            "\\b(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b");
    private static final Pattern YEAR = Pattern.compile("\\bin (20\\d{2})\\b");

    /** Both days are included. */
    record Period(LocalDate from, LocalDate to) {
    }

    private PeriodFinder() {
    }

    /** Returns null if the question has no days. */
    static Period find(String question, LocalDate today) {
        String text = question.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");

        if (text.contains("yesterday")) return day(today.minusDays(1));
        if (text.contains("tomorrow")) return day(today.plusDays(1));
        if (text.contains("today") || text.contains("tonight")) return day(today);

        Period named = findNamedPeriod(text, today);
        if (named != null) {
            return named;
        }
        try {
            return findDate(text, today);
        } catch (DateTimeException exception) {
            return null; // for example "31 February"
        }
    }

    /** "last week" is Monday to Sunday, and "this week" is Monday to today. */
    private static Period findNamedPeriod(String text, LocalDate today) {
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate firstOfMonth = today.withDayOfMonth(1);
        LocalDate firstOfYear = today.withDayOfYear(1);

        Matcher lastDays = LAST_DAYS.matcher(text);
        if (lastDays.find()) {
            int count = Math.max(1, Integer.parseInt(lastDays.group(1)));
            LocalDate end = today.plusDays(1);
            LocalDate from = switch (lastDays.group(2)) {
                case "day" -> end.minusDays(count);
                case "week" -> end.minusWeeks(count);
                default -> end.minusMonths(count);
            };
            return new Period(from, today);
        }
        if (text.matches(".*\\b(last|previous|past) week\\b.*")) return new Period(monday.minusWeeks(1), monday.minusDays(1));
        if (text.matches(".*\\b(last|previous|past) month\\b.*")) return new Period(firstOfMonth.minusMonths(1), firstOfMonth.minusDays(1));
        if (text.matches(".*\\b(last|previous|past) year\\b.*")) return new Period(firstOfYear.minusYears(1), firstOfYear.minusDays(1));
        if (text.matches(".*\\b(this|the|current) week\\b.*")) return new Period(monday, today);
        if (text.matches(".*\\b(this|the|current) month\\b.*")) return new Period(firstOfMonth, today);
        if (text.matches(".*\\b(this|the|current) year\\b.*")) return new Period(firstOfYear, today);
        return null;
    }

    private static Period findDate(String text, LocalDate today) {
        Matcher dayFirst = DAY_AND_MONTH.matcher(text);
        if (dayFirst.find()) {
            return day(date(dayFirst.group(1), dayFirst.group(2), dayFirst.group(3), today));
        }
        Matcher monthFirst = MONTH_AND_DAY.matcher(text);
        if (monthFirst.find()) {
            return day(date(monthFirst.group(2), monthFirst.group(1), monthFirst.group(3), today));
        }
        Matcher month = MONTH.matcher(NO_MONTH.matcher(text).replaceAll(" "));
        if (month.find()) {
            LocalDate first = date("1", month.group(2), month.group(3), today);
            LocalDate last = first.with(TemporalAdjusters.lastDayOfMonth());
            boolean untilToday = month.group(1) != null || last.isAfter(today); // "since November", or this month
            return new Period(first, untilToday ? today : last);
        }
        Matcher weekday = WEEKDAY.matcher(text);
        if (weekday.find()) {
            DayOfWeek name = DayOfWeek.valueOf(weekday.group(1).toUpperCase(Locale.ROOT));
            return day(today.with(TemporalAdjusters.previousOrSame(name)));
        }
        Matcher year = YEAR.matcher(text);
        if (year.find()) {
            LocalDate first = LocalDate.of(Integer.parseInt(year.group(1)), 1, 1);
            LocalDate last = first.with(TemporalAdjusters.lastDayOfYear());
            return new Period(first, last.isAfter(today) ? today : last);
        }
        return null;
    }

    /** Without a year, we take the last time: in January, "in November" means November of the year before. */
    private static LocalDate date(String day, String month, String year, LocalDate today) {
        LocalDate date = LocalDate.of(year == null ? today.getYear() : Integer.parseInt(year), findMonth(month),
                Integer.parseInt(day));
        return year == null && date.isAfter(today) ? date.minusYears(1) : date;
    }

    /** "nov" and "november" -> NOVEMBER */
    private static Month findMonth(String name) {
        String start = name.substring(0, 3).toUpperCase(Locale.ROOT);
        return Arrays.stream(Month.values()).filter(month -> month.name().startsWith(start)).findFirst().orElseThrow();
    }

    private static Period day(LocalDate day) {
        return new Period(day, day);
    }
}
