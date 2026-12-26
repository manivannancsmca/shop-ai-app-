package com.shop.payment.application;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AdminPaymentServiceTest {

    @Test
    void anOrderNumberIsFoundWithAndWithoutKd() {
        assertEquals(10001L, AdminPaymentService.findOrderNumber("KD-10001"));
        assertEquals(10001L, AdminPaymentService.findOrderNumber("kd10001"));
        assertEquals(10001L, AdminPaymentService.findOrderNumber("10001"));
    }

    @Test
    void otherTextsAreNoOrderNumber() {
        assertNull(AdminPaymentService.findOrderNumber(""));
        assertNull(AdminPaymentService.findOrderNumber("4f1c2a7e-11"));
        assertNull(AdminPaymentService.findOrderNumber("1234567890123456789"));
    }

    @Test
    void aMonthStartsAtMidnightInIndia() {
        assertEquals(Instant.parse("2026-11-30T18:30:00Z"), AdminPaymentService.startOf(YearMonth.of(2026, 12)));
    }

    @Test
    void theSpecialLettersOfLikeAreNormalLetters() {
        assertEquals("a!%b!_c!!", AdminPaymentService.escape("a%b_c!"));
    }
}
