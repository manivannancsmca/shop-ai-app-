package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ModelServiceTest {

    private static final FoundRules QUESTION = new FoundRules("Can I return it?", "", List.of());
    private static final Resource PROMPT = new ClassPathResource("prompts/rules-v3.txt");
    private static final Resource FOUND_PROMPT = new ClassPathResource("prompts/products-found-v1.txt");
    private static final Product RICE = new Product(1L, "Basmati Rice", "Long grain rice, good for biryani.", "Kadai",
            "Pantry & Staples", new BigDecimal("320.00"), "INR", Map.of("weight", "1 kg"), 3, 4.3, 12);

    private final ChatModel chatModel = mock(ChatModel.class);
    private final ToolCallingManager toolManager = mock(ToolCallingManager.class);
    private final CommerceClient shop = mock(CommerceClient.class); // finds nothing, if a test does not say more
    private final ModelService service = new ModelService(chatModel, toolManager,
            PROMPT, FOUND_PROMPT, PROMPT, PROMPT, PROMPT, 4, Duration.ofSeconds(45));

    @Test
    void theTextGrowsWithEachPiece() {
        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.just(piece("Yes, "), piece("you can.")));
        List<String> texts = new ArrayList<>();

        ModelResult result = service.askAboutRules(QUESTION, texts::add);

        assertEquals(List.of("Yes, ", "Yes, you can."), texts);
        assertEquals("Yes, you can.", result.text());
        assertFalse(result.stopped());
    }

    @Test
    void ifTheCustomerStopsTheModelStopsToo() {
        AtomicBoolean modelStopped = new AtomicBoolean();
        when(chatModel.stream(any(Prompt.class))).thenReturn(
                Flux.just(piece("Yes, ")).concatWith(Flux.never()).doOnCancel(() -> modelStopped.set(true)));

        ModelResult result = service.askAboutRules(QUESTION, text -> {
            throw new AnswerStoppedException();
        });

        assertTrue(modelStopped.get());
        assertTrue(result.stopped());
        assertTrue(result.inputTokens() > 0); // an estimate
    }

    @Test
    void ifTheModelBreaksWeSayItClearly() {
        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.error(new IllegalStateException("no model")));

        assertThrows(ServiceUnavailableException.class, () -> service.askAboutRules(QUESTION, text -> { }));
    }

    /** The first round only chose the search words. It took 7 to 20 seconds, and the customer saw nothing. */
    @Test
    void ifOurSearchIsSureTheModelNeedsOneRound() {
        String question = "Which rice is good for biryani?";
        when(shop.findProducts("token-1", question, null, null)).thenReturn(List.of(RICE));
        List<Prompt> prompts = theModelAnswers(piece("The Basmati Rice fits."));

        ModelResult result = service.askAboutProducts(List.of(), question, tools(question), text -> { });

        assertEquals("The Basmati Rice fits.", result.text());
        assertEquals(1, result.rounds());
        assertEquals("products-found-v1", result.promptVersion());
        String sent = prompts.getFirst().getContents();
        assertTrue(sent.contains("Basmati Rice: Long grain rice, good for biryani. Category Pantry & Staples, brand Kadai, "
                + "320 rupees, weight 1 kg, only 3 left, 4.3 out of 5 stars, 12 reviews"), sent);
        assertTrue(sent.endsWith("QUESTION: " + question), sent);
        assertFalse(hasTools(prompts.getFirst()));
    }

    /** The long text about the tool is not needed any more after the search. */
    @Test
    void afterTheSearchTheModelGetsTheShortPrompt() {
        String question = "Something for dinner with friends";
        when(shop.findProducts("token-1", "biryani", null, null)).thenReturn(List.of(RICE));
        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        ProductTools tools = tools(question);
        when(toolManager.executeToolCalls(any(), any())).thenAnswer(call -> {
            tools.findProducts("biryani", null);
            return ToolExecutionResult.builder().conversationHistory(List.of()).build();
        });
        List<Prompt> prompts = theModelAnswers(wishForTool(), piece("The Basmati Rice fits."));

        ModelResult result = service.askAboutProducts(List.of(), question, tools, text -> { });

        assertEquals("The Basmati Rice fits.", result.text());
        assertEquals(2, result.rounds());
        assertTrue(hasTools(prompts.get(0)));
        assertFalse(hasTools(prompts.get(1)));
        assertTrue(prompts.get(1).getContents().contains("Basmati Rice: Long grain rice"));
    }

    private ProductTools tools(String question) {
        return new ProductTools(shop, "token-1", question, List.of());
    }

    /** One answer for each round. Returns the prompts that the model got. */
    private List<Prompt> theModelAnswers(ChatResponse... answers) {
        List<Prompt> prompts = new ArrayList<>();
        when(chatModel.stream(any(Prompt.class))).thenAnswer(call -> {
            prompts.add(call.getArgument(0));
            return Flux.just(answers[prompts.size() - 1]);
        });
        return prompts;
    }

    private static boolean hasTools(Prompt prompt) {
        return prompt.getOptions() instanceof ToolCallingChatOptions options && !options.getToolCallbacks().isEmpty();
    }

    private static ChatResponse wishForTool() {
        AssistantMessage message = AssistantMessage.builder().content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall("1", "function", "findProducts", "{}"))).build();
        return new ChatResponse(List.of(new Generation(message)));
    }

    private static ChatResponse piece(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}
