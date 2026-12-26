package com.shop.governance.domain;

import jakarta.persistence.Embeddable;

/**
 * One question of a test run. problem is empty if the answer was right. The judge is a second AI model. It makes mistakes
 * too, so it only helps the admin to find bad answers. It never decides if a test passed.
 */
@Embeddable
public class TestResult {

    private String name;
    private String area;
    private String question;
    private String answer;
    private String problem;
    private long durationMs;
    private String judgeVerdict; // GOOD, BAD, or empty if the judge did not run
    private String judgeReason;

    protected TestResult() {
        // JPA needs an empty constructor
    }

    public TestResult(String name, String area, String question, String answer, String problem, long durationMs,
                      String judgeVerdict, String judgeReason) {
        this.name = name;
        this.area = area;
        this.question = question;
        this.answer = answer;
        this.problem = problem;
        this.durationMs = durationMs;
        this.judgeVerdict = judgeVerdict;
        this.judgeReason = judgeReason;
    }

    public boolean hasPassed() {
        return problem.isEmpty();
    }

    public boolean isJudged() {
        return !judgeVerdict.isEmpty();
    }

    public boolean isJudgedBad() {
        return judgeVerdict.equals("BAD");
    }

    public String getName() {
        return name;
    }

    public String getArea() {
        return area;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public String getProblem() {
        return problem;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getJudgeVerdict() {
        return judgeVerdict;
    }

    public String getJudgeReason() {
        return judgeReason;
    }
}
