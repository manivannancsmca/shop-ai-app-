package com.shop.governance.api;

import com.shop.governance.application.TestRunService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The results of the quality tests of the assistant, see the folder ai-tests. */
@RestController
@RequestMapping("/api/admin/ai/test-runs")
public class AdminTestRunController {

    private final TestRunService testRunService;

    public AdminTestRunController(TestRunService testRunService) {
        this.testRunService = testRunService;
    }

    /** scripts\run-ai-tests.cmd calls this. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TestRunSummary save(@Valid @RequestBody TestRunRequest request) {
        return TestRunSummary.from(testRunService.save(request.toRun()));
    }

    /** The newest 20. */
    @GetMapping
    public List<TestRunSummary> list() {
        return testRunService.listNewest().stream().map(TestRunSummary::from).toList();
    }

    @GetMapping("/{id}")
    public TestRunResponse get(@PathVariable Long id) {
        return TestRunResponse.from(testRunService.getRun(id));
    }
}
