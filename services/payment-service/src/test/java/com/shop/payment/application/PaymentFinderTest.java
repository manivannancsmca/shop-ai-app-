package com.shop.payment.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentFinderTest {

    @Test
    void aNameCanHaveATypingMistake() {
        assertTrue(PaymentFinder.canHaveTypingMistake("Pryia"));
        assertTrue(PaymentFinder.canHaveTypingMistake("pryia kumar"));
    }

    @Test
    void weNeverGuessANumber() {
        assertFalse(PaymentFinder.canHaveTypingMistake("KD-10012"));
        assertFalse(PaymentFinder.canHaveTypingMistake("4f1c2a7e"));
    }

    @Test
    void aVeryShortTextIsNoTypingMistake() {
        assertFalse(PaymentFinder.canHaveTypingMistake(""));
        assertFalse(PaymentFinder.canHaveTypingMistake("pr"));
    }
}
