package com.shop.governance.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TestRunTest {

    @Test
    void countsWhatPassedAndFailed() {
        TestRun run = new TestRun(Instant.now(), "abc1234",
                List.of(result(""), result(""), result("The text does not have: 10 days")));

        assertEquals(2, run.getPassed());
        assertEquals(1, run.getFailed());
    }

    private TestResult result(String problem) {
        return new TestResult("return-days", "RULES", "How long can I return it?", "10 days", problem, 4000);
    }
}
