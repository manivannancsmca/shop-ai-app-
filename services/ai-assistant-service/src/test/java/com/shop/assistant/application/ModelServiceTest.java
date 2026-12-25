package com.shop.assistant.application;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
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

    private final ChatModel chatModel = mock(ChatModel.class);
    private final ModelService service = new ModelService(chatModel, mock(ToolCallingManager.class),
            PROMPT, PROMPT, PROMPT, PROMPT, 4, Duration.ofSeconds(45));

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

    private static ChatResponse piece(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}
