package com.shop.assistant.application;

import com.shop.assistant.application.PeriodFinder.Period;
import com.shop.assistant.application.TopicFinder.FoundTopic;
import com.shop.assistant.domain.AdminTopic;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the question of an admin: what is it about, which days, and which filter?
 * It never sees data of the shop, and it cannot change anything.
 */
@Service
public class AdminQuestionService {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    /** We measured it with more than 200 questions: below this number, the first topic is often wrong. */
    static final double SURE = 0.55;
    private static final double NEARLY_AS_GOOD = 0.2;
    /** "And the returns?" after a question about orders is a new topic, but "and last month?" is not. */
    static final double NEW_TOPIC = 0.7;

    private static final Pattern ORDER_NUMBER = Pattern.compile(
            "\\bKD-?(\\d{1,18})\\b|\\border (?:number |no\\.? ?|# ?)?(\\d{4,18})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern EMAIL = Pattern.compile("\\S+@\\S+\\.\\w+");
    /** For example WELCOME10 */
    private static final Pattern COUPON_CODE = Pattern.compile("\\b[A-Z]{3,}\\d+\\b");
    private static final Pattern MORE = Pattern.compile("^(and|also|then|what about|how about)\\b[ ,]*",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern HOW_TO = Pattern.compile(
            "\\bhow to\\b|\\b(how|where) (do|can|could|should|must) (i|we)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern COMMAND = Pattern.compile(
            "^((please|can you|could you|i want to|i would like to|i need to|let me) )*"
                    + "(add|create|change|update|edit|delete|remove|cancel|refund|block|unblock|publish|hide|answer|send"
                    + "|set|stop|start|switch|approve|accept|refuse|ship|pack|upload|increase|reduce|make|write|put)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Only these lists can search a word. */
    private static final Set<AdminTopic> WITH_SEARCH = Set.of(AdminTopic.ORDERS, AdminTopic.RETURNS, AdminTopic.PAYMENTS,
            AdminTopic.STOCK, AdminTopic.PRODUCTS, AdminTopic.COUPONS, AdminTopic.CUSTOMERS, AdminTopic.REVIEWS);

    private final TopicFinder topicFinder;
    private final SearchWords searchWords;

    public AdminQuestionService(TopicFinder topicFinder, SearchWords searchWords) {
        this.topicFinder = topicFinder;
        this.searchWords = searchWords;
    }

    /**
     * @param chosenTopic if we were wrong or not sure, the admin clicks the right topic. Else it is null
     * @param earlierTopic of the question before, or null. We need it for "and last month?"
     */
    public AdminQuestion understand(String text, AdminTopic chosenTopic, AdminTopic earlierTopic) {
        return understand(text, chosenTopic, earlierTopic, LocalDate.now(INDIA));
    }

    AdminQuestion understand(String text, AdminTopic chosenTopic, AdminTopic earlierTopic, LocalDate today) {
        if (chosenTopic != null) {
            return create(chosenTopic, true, List.of(), text, today);
        }
        Matcher orderNumber = ORDER_NUMBER.matcher(text);
        if (orderNumber.find()) {
            String number = orderNumber.group(1) != null ? orderNumber.group(1) : orderNumber.group(2);
            return new AdminQuestion(AdminTopic.ORDER, true, List.of(), isHowTo(text), null, null, null, number);
        }
        if (EMAIL.matcher(text).find()) {
            return create(AdminTopic.CUSTOMERS, true, List.of(), text, today);
        }
        if (COUPON_CODE.matcher(text).find()) {
            return create(AdminTopic.COUPONS, true, List.of(), text, today);
        }

        String question = MORE.matcher(text).replaceFirst("");
        List<FoundTopic> found = topicFinder.find(question.isBlank() ? text : question);
        FoundTopic best = found.getFirst();
        if (earlierTopic != null && earlierTopic != AdminTopic.OTHER && continues(text, question, best, today)) {
            // After one order, "and yesterday?" can only mean the list, because it has no order number
            AdminTopic topic = earlierTopic == AdminTopic.ORDER ? AdminTopic.ORDERS : earlierTopic;
            return create(topic, true, getOthers(found, topic), text, today);
        }
        return create(best.topic(), best.similarity() >= SURE, getOthers(found, best.topic()), text, today);
    }

    /** "and last month?", or only "last month?" */
    private boolean continues(String text, String question, FoundTopic best, LocalDate today) {
        int words = question.split("\\s+").length;
        boolean isMore = !question.equals(text);
        boolean hasPeriod = PeriodFinder.find(question, today) != null;
        if (hasPeriod && words == 1) { // "yesterday?" has no topic
            return true;
        }
        return best.similarity() < NEW_TOPIC && (isMore || hasPeriod && words <= 3);
    }

    private AdminQuestion create(AdminTopic topic, boolean isSure, List<AdminTopic> others, String text,
                                 LocalDate today) {
        Period period = PeriodFinder.find(text, today);
        boolean isHowTo = isHowTo(text);
        return new AdminQuestion(topic, isSure, others, isHowTo,
                period == null ? null : period.from(),
                period == null ? null : period.to(),
                isHowTo ? null : AdminStatusFinder.find(topic, text), // "block Ravi" does not ask for blocked customers
                WITH_SEARCH.contains(topic) ? searchWords.find(text) : "");
    }

    private boolean isHowTo(String text) {
        return HOW_TO.matcher(text).find() || COMMAND.matcher(text.strip()).find();
    }

    /** If one topic is much better than all others, we offer no others. */
    private List<AdminTopic> getOthers(List<FoundTopic> found, AdminTopic chosen) {
        double best = found.getFirst().similarity();
        return found.stream()
                .filter(topic -> best < SURE || topic.similarity() > best - NEARLY_AS_GOOD)
                .map(FoundTopic::topic)
                .filter(topic -> topic != chosen && topic != AdminTopic.OTHER)
                .limit(3)
                .toList();
    }
}
