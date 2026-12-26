package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import com.shop.assistant.domain.Evidence;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Finds the parts of our help documents for a question, and later the parts that the answer came from. */
@Service
public class KnowledgeService {

    /** "And how long do I have?" or "Is it covered?" make no sense without the questions before. */
    private static final Pattern NEEDS_LAST_QUESTIONS =
            Pattern.compile("^and\\b|\\b(it|that|this|them)\\b", Pattern.CASE_INSENSITIVE);

    /** Prices and stock change all the time. They never come from documents. */
    private static final Pattern PRICE_OR_STOCK =
            Pattern.compile("\\b(price|much|cheaper|stock|available)\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern HOW_TO = Pattern.compile("^how (?:can|do|should) i (\\w+)", Pattern.CASE_INSENSITIVE);

    private static final int SHORT_QUESTION = 8; // words

    private final KnowledgeClient knowledgeClient;

    public KnowledgeService(KnowledgeClient knowledgeClient) {
        this.knowledgeClient = knowledgeClient;
    }

    /** The evidence is empty if our documents say nothing about it. Then it is a question about products. */
    public FoundRules findRules(String question, List<ChatMessage> oldMessages) {
        ReturnQuestion returnQuestion = ReturnQuestion.find(question);
        if (returnQuestion != null) {
            List<Evidence> rule = returnQuestion.keepRule(
                    knowledgeClient.search(returnQuestion.addWordsTo(question)));
            if (!rule.isEmpty()) {
                return new FoundRules(question, "", rule);
            }
        }
        if (!oldMessages.isEmpty() && isFollowUp(question)) {
            String earlierQuestions = getLastQuestions(oldMessages);
            List<Evidence> evidence = knowledgeClient.search(earlierQuestions + " " + question);
            if (!evidence.isEmpty()) {
                return new FoundRules(question, earlierQuestions, evidence);
            }
        }
        if (!oldMessages.isEmpty() && isPriceOfLastProduct(question)) {
            return new FoundRules(question, "", List.of());
        }
        return new FoundRules(question, "", keepNamedSection(question, knowledgeClient.search(question)));
    }

    /**
     * "How can I cancel my order?" has all words of the title "Cancel an order". So this section is the answer,
     * and the model must not mix it with others that only talk about cancelling too.
     * The verb must be in the title: "How can I get my money after I cancel an order?" asks for something else.
     */
    private List<Evidence> keepNamedSection(String question, List<Evidence> evidence) {
        Matcher howTo = HOW_TO.matcher(question.strip());
        if (!howTo.find()) {
            return evidence;
        }
        String verb = howTo.group(1).toLowerCase();
        Set<String> questionWords = getWords(question);
        List<Evidence> named = evidence.stream()
                .filter(part -> getWords(part.section()).contains(verb))
                .filter(part -> questionWords.containsAll(getWords(part.section())))
                .toList();
        return named.isEmpty() ? evidence : named;
    }

    private boolean isFollowUp(String question) {
        return needsLastQuestions(question) && !PRICE_OR_STOCK.matcher(question).find();
    }

    /** "How much is it?" */
    private boolean isPriceOfLastProduct(String question) {
        return needsLastQuestions(question) && PRICE_OR_STOCK.matcher(question).find();
    }

    private boolean needsLastQuestions(String question) {
        return question.split("\\s+").length <= SHORT_QUESTION && NEEDS_LAST_QUESTIONS.matcher(question).find();
    }

    /** Two questions, because the last one can be a short one too. */
    private String getLastQuestions(List<ChatMessage> oldMessages) {
        List<String> questions = oldMessages.stream().filter(ChatMessage::fromCustomer).map(ChatMessage::text).toList();
        return String.join(" ", questions.subList(Math.max(0, questions.size() - 2), questions.size()));
    }

    /**
     * We gave the model several parts, but it used only one or two: the parts that have the most words
     * in common with the answer. We do not ask the model for its sources, because it can invent them.
     */
    public List<Evidence> findSources(String answer, List<Evidence> evidence) {
        long best = evidence.stream().mapToLong(part -> countSameWords(answer, part)).max().orElse(0);
        if (best == 0) {
            // The answer is only "No." Then we show the two best parts
            return evidence.stream().limit(2).toList();
        }
        return evidence.stream()
                .filter(part -> countSameWords(answer, part) > best * 0.7)
                .limit(2)
                .toList();
    }

    /**
     * Our text says "Big cities get it in 2 to 4 days. All other places get it in 4 to 7 days."
     * The model often writes only the first sentence. Then we add the second one.
     */
    public String addOtherCase(String answer, List<Evidence> sources) {
        for (Evidence source : sources) {
            String[] sentences = source.text().split("(?<=[.!?])\\s+");
            for (int i = 1; i < sentences.length; i++) {
                if (sentences[i].startsWith("All other ")
                        && hasNumbersOf(answer, sentences[i - 1]) && !hasNumbersOf(answer, sentences[i])) {
                    return answer + " " + sentences[i];
                }
            }
        }
        return answer;
    }

    private boolean hasNumbersOf(String answer, String sentence) {
        Set<String> numbers = getNumbers(sentence);
        return !numbers.isEmpty() && getNumbers(answer).containsAll(numbers);
    }

    private Set<String> getNumbers(String text) {
        return Arrays.stream(text.split("\\D+")).filter(number -> !number.isEmpty()).collect(Collectors.toSet());
    }

    /**
     * The one part that has the most words in common with the answer. If two parts have the same number,
     * the words of the question decide. Null if the answer is only "Yes."
     */
    public Evidence findBestSource(String answer, String question, List<Evidence> evidence) {
        Evidence best = null;
        for (Evidence part : evidence) {
            long count = countSameWords(answer, part);
            long most = best == null ? 0 : countSameWords(answer, best);
            if (count > most || best != null && count == most
                    && countSameWords(question, part) > countSameWords(question, best)) {
                best = part;
            }
        }
        return best;
    }

    private long countSameWords(String answer, Evidence part) {
        Set<String> answerWords = getWords(answer);
        return getWords(part.section() + " " + part.text()).stream().filter(answerWords::contains).count();
    }

    /** Short words like "the" and "is" are everywhere, so we skip them. Numbers are important. */
    private Set<String> getWords(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(word -> word.length() > 3 || word.matches("\\d+"))
                .collect(Collectors.toSet());
    }
}
