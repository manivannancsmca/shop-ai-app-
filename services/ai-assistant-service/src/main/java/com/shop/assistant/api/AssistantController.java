package com.shop.assistant.api;

import com.shop.assistant.application.AllowanceService;
import com.shop.assistant.application.AnswerListener;
import com.shop.assistant.application.AnswerStoppedException;
import com.shop.assistant.application.AssistantService;
import com.shop.assistant.application.Customer;
import com.shop.assistant.application.RatingService;
import com.shop.assistant.application.SettingsService;
import com.shop.assistant.domain.Answer;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

/**
 * The customer id always comes from the login token. The browser chooses a random id for each chat.
 * A guest has no login, so "login" is null. Nobody can guess the random id, so nobody can read the chat of another guest.
 */
@RestController
@RequestMapping("/api/ai")
public class AssistantController {

    /** From the gateway. It is the internet address of the caller. */
    private static final String GUEST_ADDRESS = "X-Guest-Address";

    private static final Logger log = LoggerFactory.getLogger(AssistantController.class);

    private final AssistantService assistantService;
    private final AllowanceService allowanceService;
    private final SettingsService settingsService;
    private final RatingService ratingService;
    private final JsonMapper jsonMapper;

    public AssistantController(AssistantService assistantService, AllowanceService allowanceService,
                               SettingsService settingsService, RatingService ratingService,
                               JsonMapper jsonMapper) {
        this.assistantService = assistantService;
        this.allowanceService = allowanceService;
        this.settingsService = settingsService;
        this.ratingService = ratingService;
        this.jsonMapper = jsonMapper;
    }

    @PostMapping("/chats/{chatId}/messages")
    public AnswerResponse ask(@AuthenticationPrincipal Jwt login,
                              @RequestHeader(value = GUEST_ADDRESS, required = false) String address,
                              @PathVariable UUID chatId, @Valid @RequestBody AskRequest request) {
        return createAnswer(findCustomer(login, address), chatId, request, checkedText -> { }); // nobody looks before the end
    }

    /** The same address and the same answer, but the sentences come one after the other. The header "Accept" decides. */
    @PostMapping(value = "/chats/{chatId}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void askAndWatch(@AuthenticationPrincipal Jwt login,
                            @RequestHeader(value = GUEST_ADDRESS, required = false) String address,
                            @PathVariable UUID chatId, @Valid @RequestBody AskRequest request, HttpServletResponse response) {
        AnswerStream stream = new AnswerStream(response, jsonMapper);
        try {
            stream.sendAnswer(createAnswer(findCustomer(login, address), chatId, request, stream));
        } catch (AnswerStoppedException exception) {
            log.info("The customer stopped the answer");
        } catch (RuntimeException exception) {
            if (!stream.hasStarted()) {
                throw exception; // ApiExceptionHandler sends a normal error, for example 429
            }
            log.error("The answer broke in the middle", exception);
            stream.sendError("ASSISTANT_NOT_AVAILABLE", "Kadai could not finish the answer. Please ask again.");
        }
    }

    private AnswerResponse createAnswer(Customer customer, UUID chatId, AskRequest request, AnswerListener listener) {
        Answer answer = assistantService.ask(customer, chatId.toString(), request.text(), listener);
        String answerId = ratingService.remember(customer.id(), chatId.toString(), request.text(), answer);
        return AnswerResponse.from(answerId, answer, allowanceService.getUsedPercent(customer));
    }

    @PostMapping("/chats/{chatId}/answers/{answerId}/rating")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(@AuthenticationPrincipal Jwt login, @PathVariable UUID chatId, @PathVariable UUID answerId,
                     @Valid @RequestBody RatingRequest request) {
        ratingService.rate(findCustomer(login, null).id(), chatId.toString(), answerId.toString(), request.helpful(),
                request.reason());
    }

    @DeleteMapping("/chats/{chatId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteChat(@AuthenticationPrincipal Jwt login, @PathVariable UUID chatId) {
        assistantService.deleteChat(findCustomer(login, null).id(), chatId.toString());
    }

    @GetMapping("/usage/me")
    public UsageResponse usage(@AuthenticationPrincipal Jwt login,
                               @RequestHeader(value = GUEST_ADDRESS, required = false) String address) {
        return new UsageResponse(allowanceService.getUsedPercent(findCustomer(login, address)),
                settingsService.get().assistantOn());
    }

    private static Customer findCustomer(Jwt login, String address) {
        return login == null ? Customer.guest(address) : new Customer(login.getSubject(), login.getTokenValue());
    }
}
