package com.shop.governance.api;

import com.shop.governance.application.ListOptions;
import com.shop.governance.application.PickedAnswerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Answers that were picked by chance, for the admin page "AI safety". SecurityConfig checks the role. */
@RestController
@RequestMapping("/api/admin/ai/picked-answers")
public class AdminPickedAnswerController {

    private final PickedAnswerService pickedAnswerService;

    public AdminPickedAnswerController(PickedAnswerService pickedAnswerService) {
        this.pickedAnswerService = pickedAnswerService;
    }

    /** q: words of the question or the answer. Without good, you get the answers that nobody checked yet. */
    @GetMapping
    public PickedAnswerPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                         @RequestParam(required = false) Boolean good,
                                         @ParameterObject ListOptions options,
                                         @RequestParam(defaultValue = "0") @Min(0) int page,
                                         @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PickedAnswerPageResponse.from(pickedAnswerService.list(q, good, options, page, size));
    }

    @PutMapping("/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(@PathVariable String id, @Valid @RequestBody DecisionRequest request) {
        pickedAnswerService.decide(id, request.good());
    }

    /** "Boolean" and not "boolean": a forgotten value is an error, and not "bad". */
    public record DecisionRequest(@NotNull Boolean good) {
    }
}
