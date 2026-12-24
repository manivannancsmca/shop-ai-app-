package com.shop.governance.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiSettingsTest {

    /** 10 rupees a day. 1 million tokens cost 300 rupees to read and 1500 rupees to write. */
    private final AiSettings settings =
            new AiSettings(new BigDecimal("10"), new BigDecimal("300"), new BigDecimal("1500"));

    @Test
    void readingAndWritingHaveDifferentPrices() {
        // 2000 * 300 / 1,000,000 = 0.60 and 100 * 1500 / 1,000,000 = 0.15
        assertEquals(new BigDecimal("0.750000"), settings.calculateCost(2000, 100));
    }

    @Test
    void aFreeModelCostsNothing() {
        settings.changePrices(BigDecimal.ZERO, BigDecimal.ZERO);

        assertEquals(0, settings.calculateCost(2000, 100).signum());
        assertTrue(settings.mayAnswer(BigDecimal.ZERO));
    }

    @Test
    void theAssistantStopsWhenTheMoneyIsUsed() {
        assertTrue(settings.mayAnswer(new BigDecimal("9.99")));
        assertFalse(settings.mayAnswer(new BigDecimal("10.00")));
        assertEquals(99, settings.getUsedPercent(new BigDecimal("9.99")));
        assertEquals(125, settings.getUsedPercent(new BigDecimal("12.50")));
    }

    @Test
    void theAdminCanSwitchItOffAtAnyTime() {
        settings.changeSwitches(false, true, true, true);

        assertFalse(settings.mayAnswer(BigDecimal.ZERO));
    }
}
