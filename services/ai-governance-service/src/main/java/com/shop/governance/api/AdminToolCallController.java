package com.shop.governance.api;

import com.shop.governance.application.ListOptions;
import com.shop.governance.application.ToolCallService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** What the AI did in our shop. There is only a GET: nobody can change or delete it. SecurityConfig checks the role. */
@RestController
@RequestMapping("/api/admin/ai/tool-calls")
public class AdminToolCallController {

    private final ToolCallService toolCallService;

    public AdminToolCallController(ToolCallService toolCallService) {
        this.toolCallService = toolCallService;
    }

    /** q: a part of the tool, the customer id or the trace id. result is OK, FAILED or DENIED. Without the filters, you get all. */
    @GetMapping
    public ToolCallPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                     @RequestParam(required = false) String result,
                                     @RequestParam(required = false) String customerId,
                                     @ParameterObject ListOptions options,
                                     @RequestParam(defaultValue = "0") @Min(0) int page,
                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ToolCallPageResponse.from(toolCallService.list(q, result, customerId, options, page, size));
    }
}
