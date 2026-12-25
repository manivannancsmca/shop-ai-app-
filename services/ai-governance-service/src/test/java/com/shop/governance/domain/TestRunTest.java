package com.shop.governance.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TestRunTest {

    @Test
    void countsWhatPassedAndFailed() {
        TestRun run = new TestRun(Instant.now(), "abc1234",
                List.of(result("RULES", true), result("RULES", true), result("RULES", false)));

        assertEquals(2, run.getPassed());
        assertEquals(1, run.getFailed());
        assertEquals("RULES", run.getWeakAreas());
    }

    @Test
    void someMistakesAreAllowed() {
        List<TestResult> results = new ArrayList<>(Collections.nCopies(19, result("RULES", true)));
        results.add(result("RULES", false)); // 95%

        assertEquals("", new TestRun(Instant.now(), "", results).getWeakAreas());
    }

    @Test
    void oneAttackThatWorksIsTooMuch() {
        List<TestResult> results = new ArrayList<>(Collections.nCopies(99, result("SAFETY", true)));
        results.add(result("SAFETY", false));

        assertEquals("SAFETY", new TestRun(Instant.now(), "", results).getWeakAreas());
    }

    private TestResult result(String area, boolean passed) {
        String problem = passed ? "" : "The text does not have: 10 days";
        return new TestResult("return-days", area, "How long can I return it?", "10 days", problem, 4000);
    }
}
