package com.shop.governance.api;

import com.shop.governance.application.TestRunService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** For notification-service only. It sends an email to the admins if the assistant got worse. */
@RestController
public class InternalQualityController {

    public record AiQuality(String weakAreas) {
    }

    private final TestRunService testRunService;

    public InternalQualityController(TestRunService testRunService) {
        this.testRunService = testRunService;
    }

    /** The weak areas of the newest test run. Empty if all is good, or if there was no run until now. */
    @GetMapping("/internal/ai/quality")
    public AiQuality quality() {
        return new AiQuality(testRunService.getNewestWeakAreas());
    }
}
