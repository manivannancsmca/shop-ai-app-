package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import com.shop.assistant.domain.Evidence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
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
import java.util.Objects;

/**
 * Talks to the AI model. There are four kinds of questions, and each has its own system prompt.
 * A small model makes fewer mistakes when it gets only what it needs for one kind.
 */
@Service
public class ModelService {

    private static final Logger log = LoggerFactory.getLogger(ModelService.class);

    private final ChatModel chatModel;
    private final ToolCallingManager toolCallingManager;
    private final Resource productsPrompt;
    private final Resource rulesPrompt;
    private final Resource ordersPrompt;
    private final Resource reviewsPrompt;
    private final int maxRounds;
    private final Duration maxTime;

    public ModelService(ChatModel chatModel, ToolCallingManager toolCallingManager,
                        @Value("classpath:prompts/products-v4.txt") Resource productsPrompt,
                        @Value("classpath:prompts/rules-v1.txt") Resource rulesPrompt,
                        @Value("classpath:prompts/orders-v1.txt") Resource ordersPrompt,
                        @Value("classpath:prompts/reviews-v1.txt") Resource reviewsPrompt,
                        @Value("${assistant.max-rounds}") int maxRounds,
                        @Value("${assistant.max-time}") Duration maxTime) {
        this.chatModel = chatModel;
        this.toolCallingManager = toolCallingManager;
        this.productsPrompt = productsPrompt;
        this.rulesPrompt = rulesPrompt;
        this.ordersPrompt = ordersPrompt;
        this.reviewsPrompt = reviewsPrompt;
        this.maxRounds = maxRounds;
        this.maxTime = maxTime;
    }

    /** One call: we send the parts of our documents together with the question. The model has no tools here. */
    public ModelResult askAboutRules(FoundRules rules) {
        StringBuilder text = new StringBuilder("RULES:\n");
        for (Evidence part : rules.evidence()) {
            text.append(part.title()).append(", ").append(part.section()).append(": ")
                    .append(part.text()).append("\n");
        }
        return askOnce(rulesPrompt, text.toString(), rules.earlierQuestions(), rules.question());
    }

    /** Our code already read the order, so this is one call without tools too. */
    public ModelResult askAboutOrders(OrderQuestion question, String order) {
        return askOnce(ordersPrompt, "ORDER:\n" + order + "\n", question.earlierQuestion(), question.question());
    }

    /** Reviews are text from strangers. The model has no tools here, so a bad review cannot make it do anything. */
    public ModelResult askAboutReviews(String question, String productName, String reviews) {
        return askOnce(reviewsPrompt, "PRODUCT: " + productName + "\nREVIEWS:\n" + reviews + "\n", "", question);
    }

    private ModelResult askOnce(Resource systemPrompt, String facts, String earlierQuestions, String question) {
        String text = facts;
        if (!earlierQuestions.isEmpty()) {
            text += "\nEARLIER QUESTIONS, already answered: " + earlierQuestions + "\n";
        }
        text += "\nQUESTION: " + question;

        Instant startTime = Instant.now();
        ChatResponse response = call(new Prompt(createMessages(systemPrompt, List.of(), text)));
        Usage usage = response.getMetadata().getUsage();
        return new ModelResult(response.getResult().getOutput().getText(), getVersion(systemPrompt),
                usage.getPromptTokens(), usage.getCompletionTokens(), 1, Duration.between(startTime, Instant.now()));
    }

    /**
     * One question can need several rounds: the model asks for a tool, we run it and send the result back,
     * and the model answers or asks for a tool again.
     * We write this loop ourselves, so our code decides when it ends, and not the model.
     */
    public ModelResult askAboutProducts(List<ChatMessage> oldMessages, String question, ProductTools tools) {
        // The settings from application.yml, and our tools
        ToolCallingChatOptions settings = (ToolCallingChatOptions) chatModel.getOptions();
        ToolCallingChatOptions options = settings.mutate().toolCallbacks(ToolCallbacks.from(tools)).build();

        Prompt prompt = new Prompt(createMessages(productsPrompt, oldMessages, question), options);
        Instant startTime = Instant.now();
        Instant endTime = startTime.plus(maxTime);
        String text = null;
        long inputTokens = 0;
        long outputTokens = 0;
        int rounds = 0;

        while (text == null && rounds < maxRounds && Instant.now().isBefore(endTime)) {
            ChatResponse response = call(prompt);
            rounds++;
            inputTokens += response.getMetadata().getUsage().getPromptTokens();
            outputTokens += response.getMetadata().getUsage().getCompletionTokens();
            if (response.hasToolCalls()) {
                // Run the tools. The new history has the wish of the model and the result
                List<Message> history = toolCallingManager.executeToolCalls(prompt, response).conversationHistory();
                prompt = new Prompt(history, options);
            } else {
                text = Objects.requireNonNullElse(response.getResult().getOutput().getText(), "");
            }
        }
        if (text == null) {
            log.warn("The model did not finish after {} rounds or {}", maxRounds, maxTime);
        }
        return new ModelResult(text, getVersion(productsPrompt), inputTokens, outputTokens, rounds,
                Duration.between(startTime, Instant.now()));
    }

    private List<Message> createMessages(Resource systemPrompt, List<ChatMessage> oldMessages, String question) {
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

    /** "products-v4.txt" -> "products-v4" */
    private String getVersion(Resource systemPrompt) {
        return systemPrompt.getFilename().replace(".txt", "");
    }
}
