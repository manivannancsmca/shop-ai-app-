package com.shop.governance.api;

import com.shop.governance.domain.TestRun;

import java.time.Instant;

/** One line in the list of test runs. */
public record TestRunSummary(Long id, Instant startedAt, String codeVersion, int passed, int failed,
                             String weakAreas) {

    public static TestRunSummary from(TestRun run) {
        return new TestRunSummary(run.getId(), run.getStartedAt(), run.getCodeVersion(), run.getPassed(),
                run.getFailed(), run.getWeakAreas());
    }
}
