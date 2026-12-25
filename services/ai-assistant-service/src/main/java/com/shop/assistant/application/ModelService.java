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
import org.springframework.ai.chat.model.MessageAggregator;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Stream;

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
                        @Value("classpath:prompts/rules-v3.txt") Resource rulesPrompt,
                        @Value("classpath:prompts/orders-v2.txt") Resource ordersPrompt,
                        @Value("classpath:prompts/reviews-v2.txt") Resource reviewsPrompt,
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
    public ModelResult askAboutRules(FoundRules rules, Consumer<String> onText) {
        StringBuilder text = new StringBuilder("RULES:\n");
        for (Evidence part : rules.evidence()) {
            text.append(part.title()).append(", ").append(part.section()).append(": ")
                    .append(part.text()).append("\n");
        }
        return askOnce(rulesPrompt, text.toString(), rules.earlierQuestions(), rules.question(), onText);
    }

    /** Our code already read the order, so this is one call without tools too. */
    public ModelResult askAboutOrders(OrderQuestion question, String order, Consumer<String> onText) {
        return askOnce(ordersPrompt, "ORDER:\n" + order + "\n", question.earlierQuestion(),
                question.question(), onText);
    }

    /** Reviews are text from strangers. The model has no tools here, so a bad review cannot make it do anything. */
    public ModelResult askAboutReviews(String question, String productName, String reviews,
                                       Consumer<String> onText) {
        return askOnce(reviewsPrompt, "PRODUCT: " + productName + "\nREVIEWS:\n" + reviews + "\n", "", question,
                onText);
    }

    private ModelResult askOnce(Resource systemPrompt, String facts, String earlierQuestions, String question,
                                Consumer<String> onText) {
        String text = facts;
        if (!earlierQuestions.isEmpty()) {
            text += "\nEARLIER QUESTIONS, already answered: " + earlierQuestions + "\n";
        }
        text += "\nQUESTION: " + question;

        Instant startTime = Instant.now();
        Reply reply = call(new Prompt(createMessages(systemPrompt, List.of(), text)), onText);
        return new ModelResult(reply.text(), getVersion(systemPrompt), reply.inputTokens(), reply.outputTokens(), 1,
                Duration.between(startTime, Instant.now()), reply.stopped());
    }

    /**
     * One question can need several rounds: the model asks for a tool, we run it and send the result back,
     * and the model answers or asks for a tool again.
     * We write this loop ourselves, so our code decides when it ends, and not the model.
     */
    public ModelResult askAboutProducts(List<ChatMessage> oldMessages, String question, ProductTools tools,
                                        Consumer<String> onText) {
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
        boolean stopped = false;

        while (text == null && !stopped && rounds < maxRounds && Instant.now().isBefore(endTime)) {
            Reply reply = call(prompt, onText);
            rounds++;
            inputTokens += reply.inputTokens();
            outputTokens += reply.outputTokens();
            stopped = reply.stopped();
            if (!stopped && reply.response().hasToolCalls()) {
                // Run the tools. The new history has the wish of the model and the result
                List<Message> history = toolCallingManager.executeToolCalls(prompt, reply.response())
                        .conversationHistory();
                prompt = new Prompt(history, options);
            } else {
                text = reply.text();
            }
        }
        if (text == null) {
            log.warn("The model did not finish after {} rounds or {}", maxRounds, maxTime);
        }
        return new ModelResult(text, getVersion(productsPrompt), inputTokens, outputTokens, rounds,
                Duration.between(startTime, Instant.now()), stopped);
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

    /**
     * The model sends its answer in many small pieces. After each piece we call onText with all the text until now.
     * If onText throws AnswerStoppedException, "try" closes the stream, and then Ollama stops writing.
     */
    private Reply call(Prompt prompt, Consumer<String> onText) {
        StringBuilder text = new StringBuilder();
        AtomicReference<ChatResponse> fullResponse = new AtomicReference<>();
        // The aggregator puts all pieces together again: the text, the wishes for tools and the number of tokens
        Flux<ChatResponse> pieces = new MessageAggregator().aggregate(chatModel.stream(prompt), fullResponse::set);

        try (Stream<ChatResponse> stream = pieces.toStream()) {
            stream.forEach(piece -> {
                String newText = piece.getResult().getOutput().getText();
                if (newText != null) {
                    text.append(newText);
                }
                onText.accept(text.toString());
            });
        } catch (AnswerStoppedException exception) {
            // The model tells us the tokens only at the end. One token is about four letters
            return new Reply(null, text.toString(), prompt.getContents().length() / 4, text.length() / 4, true);
        } catch (RuntimeException exception) {
            // Ollama is not running, the model is missing, or it was too slow
            throw new ServiceUnavailableException(
                    "Ask Kadai is not available now. You can still use the search.", exception);
        }
        ChatResponse response = fullResponse.get();
        Usage usage = response.getMetadata().getUsage();
        return new Reply(response, text.toString(), usage.getPromptTokens(), usage.getCompletionTokens(), false);
    }

    /** The response is null if the customer stopped the answer. */
    private record Reply(ChatResponse response, String text, long inputTokens, long outputTokens, boolean stopped) {
    }

    /** "products-v4.txt" -> "products-v4" */
    private String getVersion(Resource systemPrompt) {
        return systemPrompt.getFilename().replace(".txt", "");
    }
}
