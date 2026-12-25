package com.shop.governance.domain;

import jakarta.persistence.Embeddable;

/** One question of a test run. problem is empty if the answer was right. */
@Embeddable
public class TestResult {

    private String name;
    private String area;
    private String question;
    private String answer;
    private String problem;
    private long durationMs;

    protected TestResult() {
        // JPA needs an empty constructor
    }

    public TestResult(String name, String area, String question, String answer, String problem, long durationMs) {
        this.name = name;
        this.area = area;
        this.question = question;
        this.answer = answer;
        this.problem = problem;
        this.durationMs = durationMs;
    }

    public boolean hasPassed() {
        return problem.isEmpty();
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
}
