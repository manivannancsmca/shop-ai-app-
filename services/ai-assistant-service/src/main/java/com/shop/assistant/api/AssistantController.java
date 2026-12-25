package com.shop.assistant.api;

import com.shop.assistant.application.AllowanceService;
import com.shop.assistant.application.AssistantService;
import com.shop.assistant.application.Customer;
import com.shop.assistant.application.RatingService;
import com.shop.assistant.application.SettingsService;
import com.shop.assistant.domain.Answer;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** The customer id always comes from the login token. The browser chooses a random id for each chat. */
@RestController
@RequestMapping("/api/ai")
public class AssistantController {

    private final AssistantService assistantService;
    private final AllowanceService allowanceService;
    private final SettingsService settingsService;
    private final RatingService ratingService;

    public AssistantController(AssistantService assistantService, AllowanceService allowanceService,
                               SettingsService settingsService, RatingService ratingService) {
        this.assistantService = assistantService;
        this.allowanceService = allowanceService;
        this.settingsService = settingsService;
        this.ratingService = ratingService;
    }

    @PostMapping("/chats/{chatId}/messages")
    public AnswerResponse ask(@AuthenticationPrincipal Jwt login, @PathVariable UUID chatId,
                              @Valid @RequestBody AskRequest request) {
        Customer customer = new Customer(login.getSubject(), login.getTokenValue());
        Answer answer = assistantService.ask(customer, chatId.toString(), request.text());
        String answerId = ratingService.remember(login.getSubject(), chatId.toString(), request.text(), answer);
        return AnswerResponse.from(answerId, answer, allowanceService.getUsedPercent(login.getSubject()));
    }

    @PostMapping("/chats/{chatId}/answers/{answerId}/rating")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(@AuthenticationPrincipal Jwt login, @PathVariable UUID chatId, @PathVariable UUID answerId,
                     @Valid @RequestBody RatingRequest request) {
        ratingService.rate(login.getSubject(), chatId.toString(), answerId.toString(), request.helpful(),
                request.reason());
    }

    @DeleteMapping("/chats/{chatId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteChat(@AuthenticationPrincipal Jwt login, @PathVariable UUID chatId) {
        assistantService.deleteChat(login.getSubject(), chatId.toString());
    }

    @GetMapping("/usage/me")
    public UsageResponse usage(@AuthenticationPrincipal Jwt login) {
        return new UsageResponse(allowanceService.getUsedPercent(login.getSubject()),
                settingsService.get().assistantOn());
    }
}
