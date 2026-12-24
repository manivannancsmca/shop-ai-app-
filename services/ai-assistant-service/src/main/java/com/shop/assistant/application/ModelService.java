package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Talks to the AI model. One question can need several rounds:
 * the model asks for a tool, we run it and send the result back, and the model answers or asks for a tool again.
 * We write this loop ourselves, so our code decides when it ends, and not the model.
 */
@Service
public class ModelService {

    private static final Logger log = LoggerFactory.getLogger(ModelService.class);

    private final ChatModel chatModel;
    private final ToolCallingManager toolCallingManager;
    private final Resource systemPrompt;
    private final int maxRounds;
    private final Duration maxTime;

    public ModelService(ChatModel chatModel, ToolCallingManager toolCallingManager,
                        @Value("classpath:prompts/system-v1.txt") Resource systemPrompt,
                        @Value("${assistant.max-rounds}") int maxRounds,
                        @Value("${assistant.max-time}") Duration maxTime) {
        this.chatModel = chatModel;
        this.toolCallingManager = toolCallingManager;
        this.systemPrompt = systemPrompt;
        this.maxRounds = maxRounds;
        this.maxTime = maxTime;
    }

    public ModelResult ask(List<ChatMessage> oldMessages, String question, ProductTools tools) {
        // The settings from application.yml, and our tools
        ToolCallingChatOptions settings = (ToolCallingChatOptions) chatModel.getOptions();
        ToolCallingChatOptions options = settings.mutate().toolCallbacks(ToolCallbacks.from(tools)).build();

        Prompt prompt = new Prompt(createMessages(oldMessages, question), options);
        Instant endTime = Instant.now().plus(maxTime);
        long usedTokens = 0;

        for (int round = 1; round <= maxRounds && Instant.now().isBefore(endTime); round++) {
            ChatResponse response = call(prompt);
            usedTokens += response.getMetadata().getUsage().getTotalTokens();
            if (!response.hasToolCalls()) {
                return new ModelResult(response.getResult().getOutput().getText(), usedTokens);
            }
            // Run the tools. The new history has the wish of the model and the result
            List<Message> history = toolCallingManager.executeToolCalls(prompt, response).conversationHistory();
            prompt = new Prompt(history, options);
        }
        log.warn("The model did not finish after {} rounds or {}", maxRounds, maxTime);
        return new ModelResult(null, usedTokens);
    }

    private List<Message> createMessages(List<ChatMessage> oldMessages, String question) {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(systemPrompt));
        for (ChatMessage message : oldMessages) {
            messages.add(message.fromCustomer()
                    ? new UserMessage(message.text())
                    : new AssistantMessage(message.text()));
        }
        messages.add(new UserMessage(question));
        return messages;
    }

    private ChatResponse call(Prompt prompt) {
        try {
            return chatModel.call(prompt);
        } catch (RuntimeException exception) {
            // Ollama is not running, the model is missing, or it was too slow
            throw new ServiceUnavailableException(
                    "Ask Kadai is not available now. You can still use the search.", exception);
        }
    }
}
