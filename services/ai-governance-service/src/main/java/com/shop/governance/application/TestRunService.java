package com.shop.governance.application;

import com.shop.governance.domain.NotFoundException;
import com.shop.governance.domain.TestRun;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** The results of scripts\run-ai-tests.cmd. The script asks the questions, and we only save what it found. */
@Service
public class TestRunService {

    private final TestRunRepository testRunRepository;

    public TestRunService(TestRunRepository testRunRepository) {
        this.testRunRepository = testRunRepository;
    }

    @Transactional
    public TestRun save(TestRun run) {
        return testRunRepository.save(run);
    }

    @Transactional(readOnly = true)
    public List<TestRun> listNewest() {
        return testRunRepository.findTop20ByOrderByIdDesc();
    }

    @Transactional(readOnly = true)
    public String getNewestWeakAreas() {
        return testRunRepository.findFirstByOrderByIdDesc().map(TestRun::getWeakAreas).orElse("");
    }

    @Transactional(readOnly = true)
    public TestRun getRun(Long id) {
        return testRunRepository.findWithResultsById(id)
                .orElseThrow(() -> new NotFoundException("There is no test run with this number."));
    }
}
