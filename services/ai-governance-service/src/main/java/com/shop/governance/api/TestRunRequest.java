package com.shop.governance.api;

import com.shop.governance.domain.TestResult;
import com.shop.governance.domain.TestRun;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/** What scripts\run-ai-tests.cmd sends. problem is empty if the test passed, and judgeVerdict if the judge did not run. */
public record TestRunRequest(@NotNull Instant startedAt, @NotNull @Size(max = 50) String codeVersion,
                             @NotEmpty @Size(max = 500) List<@Valid @NotNull ResultRequest> results) {

    public record ResultRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 20) String area,
                                @NotBlank @Size(max = 500) String question, @NotNull @Size(max = 2000) String answer,
                                @NotNull @Size(max = 500) String problem, @Min(0) long durationMs,
                                @NotNull @Pattern(regexp = "GOOD|BAD|") String judgeVerdict,
                                @NotNull @Size(max = 500) String judgeReason) {
    }

    public TestRun toRun() {
        return new TestRun(startedAt, codeVersion, results.stream()
                .map(result -> new TestResult(result.name(), result.area(), result.question(), result.answer(),
                        result.problem(), result.durationMs(), result.judgeVerdict(), result.judgeReason()))
                .toList());
    }
}
