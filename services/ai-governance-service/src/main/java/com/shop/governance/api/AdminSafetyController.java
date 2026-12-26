package com.shop.governance.api;

import com.shop.governance.application.ListOptions;
import com.shop.governance.application.SafetyReport;
import com.shop.governance.application.SafetyService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** For the admin page "AI safety". SecurityConfig checks the role. */
@RestController
@RequestMapping("/api/admin/ai")
public class AdminSafetyController {

    private final SafetyService safetyService;

    public AdminSafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    /** At most 30 days, because we delete older texts. */
    @GetMapping("/safety")
    public SafetyReport report(@RequestParam(defaultValue = "7") @Min(1) @Max(30) int days) {
        return safetyService.getReport(days);
    }

    /** q: words of the question or the answer. guardrail is for example WRONG_NUMBER. Without it, you get all. */
    @GetMapping("/blocks")
    public BlockPageResponse blocks(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                    @RequestParam(required = false) String guardrail,
                                    @ParameterObject ListOptions options,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return BlockPageResponse.from(safetyService.listBlocks(q, guardrail, options, page, size));
    }

    /** The answers that customers did not like. checked=false: nobody looked at them yet. */
    @GetMapping("/flagged-answers")
    public FlaggedAnswerPageResponse flaggedAnswers(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                                    @RequestParam(defaultValue = "false") boolean checked,
                                                    @ParameterObject ListOptions options,
                                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return FlaggedAnswerPageResponse.from(safetyService.listFlaggedAnswers(q, checked, options, page, size));
    }

    @PostMapping("/flagged-answers/{id}/check")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void check(@PathVariable String id) {
        safetyService.checkAnswer(id);
    }
}
