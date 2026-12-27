package com.shop.assistant.application;

import com.shop.assistant.domain.AdminTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Finds the topic of a question. The file admin/topics.txt has example questions for each topic. We turn every example
 * into a vector (a list of numbers for its meaning), and the topic of the most similar example wins.
 * A clear word helps: with "returns" in the question, the topic RETURNS gets some extra points.
 * This is faster than a chat model, and with our small models it makes fewer mistakes.
 */
@Component
public class TopicFinder {

    private static final Logger log = LoggerFactory.getLogger(TopicFinder.class);

    /** TOPIC [clear words]: question | question */
    private static final Pattern LINE = Pattern.compile("([A-Z_]+)(?: \\[(.+)])?: (.+)");
    private static final double EXTRA = 0.12;

    /** similarity: 1 = the same meaning as an example, 0 = nothing in common. */
    public record FoundTopic(AdminTopic topic, double similarity) {
    }

    private final EmbeddingModel embeddingModel;
    private final Map<AdminTopic, List<String>> examples = new EnumMap<>(AdminTopic.class);
    private final Map<String, AdminTopic> clearWords = new HashMap<>();
    /** The vectors of the examples. One thread writes them, and the questions read them in other threads. */
    private final Map<AdminTopic, List<float[]>> vectors = new ConcurrentHashMap<>();

    public TopicFinder(EmbeddingModel embeddingModel, @Value("classpath:admin/topics.txt") Resource topicsFile)
            throws IOException {
        this.embeddingModel = embeddingModel;
        topicsFile.getContentAsString(StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .forEach(this::readLine);
    }

    private void readLine(String line) {
        Matcher parts = LINE.matcher(line);
        if (!parts.matches()) {
            throw new IllegalStateException("Wrong line in the file with the topics: " + line);
        }
        AdminTopic topic = AdminTopic.valueOf(parts.group(1));
        if (parts.group(2) != null) {
            List.of(parts.group(2).split(" ")).forEach(word -> clearWords.put(word, topic));
        }
        examples.put(topic, Arrays.stream(parts.group(3).split("\\|")).map(String::strip).toList());
    }

    /**
     * On a busy computer this can need a minute, so we do it after the start, and not when the first admin asks.
     * One topic after the other: if the model stops in the middle, we continue there the next time.
     */
    @Scheduled(fixedDelayString = "${assistant.prepare-topics-every}")
    public void prepare() {
        try {
            for (AdminTopic topic : examples.keySet()) {
                if (!vectors.containsKey(topic)) {
                    vectors.put(topic, embeddingModel.embed(examples.get(topic)));
                }
            }
        } catch (RuntimeException exception) {
            log.warn("We cannot prepare the topics for admins, and try it again: {}", exception.getMessage());
        }
    }

    /** All topics. The best one is the first. */
    public List<FoundTopic> find(String question) {
        if (vectors.size() < examples.size()) {
            throw new ServiceUnavailableException(
                    "Kadai is not ready yet. Please ask again in a minute. All pages in the menu already work.", null);
        }
        float[] vector;
        try {
            vector = embeddingModel.embed(question);
        } catch (RuntimeException exception) { // Ollama is not running, or the model is missing
            throw new ServiceUnavailableException(
                    "Kadai cannot read your question now. All pages in the menu still work.", exception);
        }

        Set<AdminTopic> namedTopics = findClearWords(question);
        List<FoundTopic> found = new ArrayList<>();
        vectors.forEach((topic, topicVectors) -> {
            double similarity = topicVectors.stream().mapToDouble(example -> compare(vector, example)).max().orElse(0);
            found.add(new FoundTopic(topic, namedTopics.contains(topic) ? similarity + EXTRA : similarity));
        });
        found.sort(Comparator.comparing(FoundTopic::similarity).reversed());
        return found;
    }

    private Set<AdminTopic> findClearWords(String question) {
        return Arrays.stream(question.toLowerCase(Locale.ROOT).split("[^\\p{L}]+"))
                .filter(clearWords::containsKey)
                .map(clearWords::get)
                .collect(Collectors.toSet());
    }

    /** All vectors of Ollama have the length 1. Then this sum is the similarity. */
    private double compare(float[] first, float[] second) {
        double sum = 0;
        for (int i = 0; i < first.length; i++) {
            sum += first[i] * second[i];
        }
        return sum;
    }
}
