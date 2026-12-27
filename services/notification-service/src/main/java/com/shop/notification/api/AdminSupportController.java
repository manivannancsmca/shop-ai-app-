package com.shop.notification.api;

import com.shop.notification.application.ListOptions;
import com.shop.notification.application.SupportService;
import com.shop.notification.domain.SupportStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Our team reads and answers the questions of all customers. */
@RestController
@RequestMapping("/api/admin/support-requests")
public class AdminSupportController {

    private final SupportService supportService;

    public AdminSupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @GetMapping
    public SupportRequestPageResponse list(@RequestParam(required = false) SupportStatus status,
                                           @ParameterObject ListOptions options,
                                           @RequestParam(defaultValue = "0") @Min(0) int page,
                                           @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return SupportRequestPageResponse.from(supportService.listAll("", status, options, page, size));
    }

    /**
     * POST and not GET, because the text can be a name or a mobile number from a question. The address of a call
     * is written into logs and traces, and personal data must not be there. The body is not written anywhere.
     */
    @PostMapping("/search")
    public SupportRequestPageResponse search(@Valid @RequestBody SearchSupportRequest request) {
        return SupportRequestPageResponse.from(supportService.listAll(
                request.text(), request.status(), request.options(), request.page(), request.size()));
    }

    /** Everything that the customer and our team wrote about this question, the oldest first. */
    @GetMapping("/{id}/conversation")
    public List<SupportRequestResponse> getConversation(@PathVariable Long id) {
        return supportService.getConversation(id).stream().map(SupportRequestResponse::from).toList();
    }

    @PostMapping("/{id}/answer")
    public SupportRequestResponse answer(@PathVariable Long id, @Valid @RequestBody SupportAnswerRequest request) {
        return SupportRequestResponse.from(supportService.answer(id, request.answer()));
    }
}
