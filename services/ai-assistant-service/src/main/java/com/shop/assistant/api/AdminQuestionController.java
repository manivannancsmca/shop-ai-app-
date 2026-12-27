package com.shop.assistant.api;

import com.shop.assistant.application.AdminQuestion;
import com.shop.assistant.application.AdminQuestionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ask Kadai for admins. SecurityConfig allows only users with the role ADMIN.
 * POST and not GET: the question can have the name of a customer, and addresses are in the logs.
 */
@RestController
@RequestMapping("/api/admin/assistant")
public class AdminQuestionController {

    private final AdminQuestionService adminQuestionService;

    public AdminQuestionController(AdminQuestionService adminQuestionService) {
        this.adminQuestionService = adminQuestionService;
    }

    @PostMapping("/questions")
    public AdminQuestion understand(@Valid @RequestBody AdminQuestionRequest request) {
        return adminQuestionService.understand(request.text(), request.chosenTopic(), request.earlierTopic());
    }
}
