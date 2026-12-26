package com.shop.governance.api;

import com.shop.governance.domain.TestRun;

import java.util.List;

public record TestRunResponse(TestRunSummary run, List<ResultResponse> results) {

    public record ResultResponse(String name, String area, String question, String answer, String problem,
                                 long durationMs, String judgeVerdict, String judgeReason) {
    }

    public static TestRunResponse from(TestRun run) {
        List<ResultResponse> results = run.getResults().stream()
                .map(result -> new ResultResponse(result.getName(), result.getArea(), result.getQuestion(),
                        result.getAnswer(), result.getProblem(), result.getDurationMs(), result.getJudgeVerdict(),
                        result.getJudgeReason()))
                .toList();
        return new TestRunResponse(TestRunSummary.from(run), results);
    }
}
