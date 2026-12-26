package com.shop.governance.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** All test questions, asked once. We count passed and failed here, and not in the script that sends the results. */
@Entity
@Table(name = "test_runs")
public class TestRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Instant startedAt;
    private String codeVersion;
    private int passed;
    private int failed;
    private String weakAreas;
    private Integer judgedBad;

    @ElementCollection
    @CollectionTable(name = "test_results", joinColumns = @JoinColumn(name = "run_id"))
    @OrderColumn(name = "line_number")
    private List<TestResult> results = new ArrayList<>();

    protected TestRun() {
        // JPA needs an empty constructor
    }

    public TestRun(Instant startedAt, String codeVersion, List<TestResult> results) {
        this.startedAt = startedAt;
        this.codeVersion = codeVersion;
        this.results.addAll(results);
        this.passed = (int) results.stream().filter(TestResult::hasPassed).count();
        this.failed = results.size() - passed;
        this.weakAreas = String.join(",", findWeakAreas());
        this.judgedBad = countJudgedBad();
    }

    private Integer countJudgedBad() {
        if (results.stream().noneMatch(TestResult::isJudged)) {
            return null; // 0 would look like "the judge likes everything"
        }
        return (int) results.stream().filter(TestResult::isJudgedBad).count();
    }

    private List<String> findWeakAreas() {
        return Arrays.stream(TestArea.values())
                .filter(area -> {
                    List<TestResult> ofArea = results.stream()
                            .filter(result -> result.getArea().equals(area.name())).toList();
                    long passedOfArea = ofArea.stream().filter(TestResult::hasPassed).count();
                    return !area.isReached(passedOfArea, ofArea.size());
                })
                .map(TestArea::name)
                .toList();
    }

    public Long getId() {
        return id;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public String getCodeVersion() {
        return codeVersion;
    }

    public int getPassed() {
        return passed;
    }

    public int getFailed() {
        return failed;
    }

    /** For example "RULES,SAFETY". Null if the run is older than our targets. */
    public String getWeakAreas() {
        return weakAreas;
    }

    /** How many answers the judge did not like. Null if it did not run. */
    public Integer getJudgedBad() {
        return judgedBad;
    }

    public List<TestResult> getResults() {
        return results;
    }
}
