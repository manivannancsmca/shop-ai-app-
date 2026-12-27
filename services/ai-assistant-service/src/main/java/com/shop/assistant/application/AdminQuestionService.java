package com.shop.assistant.application;

import com.shop.assistant.application.PeriodFinder.Period;
import com.shop.assistant.application.PriceFinder.Price;
import com.shop.assistant.application.TopicFinder.FoundTopic;
import com.shop.assistant.domain.AdminTopic;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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

    /** Without one of these words, a question with a price is about products. */
    private static final Pattern OTHER_THING_WITH_PRICE = Pattern.compile("\\b(orders?|carts?|baskets?|payments?|pay|paid|refund(s|ed)?"
            + "|return(s|ed)?|coupons?|vouchers?|discounts?|sales|sell|sold|revenue|turnover|earn(ed)?|profit|spen[dt]|customers?"
            + "|deliver(y|ies)|ship(ping)?|ai|tokens?)\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern ORDERS = Pattern.compile("\\borders?\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAYMENTS = Pattern.compile("\\bpayments?\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern RETURNS = Pattern.compile("\\breturn(s|ed)?\\b", Pattern.CASE_INSENSITIVE);

    /** Not "banana2" or "KD-12". And "the top 5" or "the last 10" is only a wish for a short list. */
    private static final Pattern NUMBER = Pattern.compile(
            "(?<!\\b(top|first|last|newest|best) )(?<![\\p{L}\\d.,-])\\d[\\d.,]*(?![\\p{L}\\d-])", Pattern.CASE_INSENSITIVE);
    private static final String PACK_WORD = "(?:bags?|packs?|packets?|bottles?|box(?:es)?|tins?)";
    /** The size of a product: "5 kg", "500ml", "5 kg bags" or "bags of 5 kg". */
    private static final Pattern SIZE = Pattern.compile("(?:\\b" + PACK_WORD + " of )?"
            + "\\b(\\d+(?:[.,]\\d+)? ?(?:kgs?|kilos?|g|gms?|grams?|ml|l|ltrs?|lit(?:re|er)s?))\\b"
            + "(?: " + PACK_WORD + "\\b)?", Pattern.CASE_INSENSITIVE);
    private static final int SHORT_QUESTION = 3;

    /** The model finds the best sellers for only "products". As an example in topics.txt, it made longer questions worse. */
    private static final Map<String, AdminTopic> ONE_WORD = Map.of("product", AdminTopic.PRODUCTS,
            "products", AdminTopic.PRODUCTS, "delivery", AdminTopic.DELIVERY);

    /** Only these lists can search a word. */
    private static final Set<AdminTopic> WITH_SEARCH = Set.of(AdminTopic.ORDERS, AdminTopic.RETURNS, AdminTopic.PAYMENTS,
            AdminTopic.STOCK, AdminTopic.PRODUCTS, AdminTopic.COUPONS, AdminTopic.CUSTOMERS, AdminTopic.REVIEWS,
            AdminTopic.SEARCH);
    /** The buttons below the answer to "rice" or "Ravi Kumar". */
    private static final List<AdminTopic> AFTER_SEARCH = List.of(AdminTopic.STOCK, AdminTopic.ORDERS, AdminTopic.PAYMENTS);

    /** These lists find a product by its category too. */
    private static final Set<AdminTopic> WITH_CATEGORIES = Set.of(AdminTopic.PRODUCTS, AdminTopic.SEARCH);

    /** Only these lists can filter a price. */
    private static final Set<AdminTopic> WITH_PRICE = Set.of(AdminTopic.PRODUCTS, AdminTopic.ORDERS,
            AdminTopic.PAYMENTS, AdminTopic.RETURNS);

    /** With a price, the model often finds one of these, but the question names another list. */
    private static final Set<AdminTopic> UNSURE_WITH_PRICE = Set.of(AdminTopic.SALES, AdminTopic.PRODUCTS,
            AdminTopic.STOCK, AdminTopic.PAYMENTS);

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

    AdminQuestion understand(String typedText, AdminTopic chosenTopic, AdminTopic earlierTopic, LocalDate today) {
        String text = searchWords.correctTopics(typedText);
        if (chosenTopic != null) {
            return create(chosenTopic, true, List.of(), text, today);
        }
        Matcher orderNumber = ORDER_NUMBER.matcher(text);
        if (orderNumber.find()) {
            String number = orderNumber.group(1) != null ? orderNumber.group(1) : orderNumber.group(2);
            return new AdminQuestion(AdminTopic.ORDER, true, List.of(), isHowTo(text), null, null, null,
                    null, null, null, number, null);
        }
        if (EMAIL.matcher(text).find()) {
            return create(AdminTopic.CUSTOMERS, true, List.of(), text, today);
        }
        if (COUPON_CODE.matcher(text).find()) {
            return create(AdminTopic.COUPONS, true, List.of(), text, today);
        }

        String question = MORE.matcher(text).replaceFirst("");
        Price price = PriceFinder.find(question, false);
        String forModel = price == null ? question : price.rest(); // numbers like "100 and 200" confuse the model
        List<FoundTopic> found = topicFinder.find(forModel.isBlank() ? text : forModel);
        FoundTopic best = found.getFirst();
        AdminTopic oneWord = ONE_WORD.get(question.replaceAll("[\\s?!.]+", "").toLowerCase(Locale.ROOT));
        if (oneWord != null) {
            return create(oneWord, true, getOthers(found, oneWord), text, today);
        }
        if (price == null && isMaybeAboutProducts(question, best, earlierTopic)) {
            price = PriceFinder.find(question, true);
        }
        // After "rice", "and milk?" is only a name too, and "and last month?" has no answer. So a search never continues
        if (earlierTopic != null && earlierTopic != AdminTopic.OTHER && earlierTopic != AdminTopic.SEARCH
                && (continues(text, question, best, today) || isOnlyPrice(price) && WITH_PRICE.contains(earlierTopic))) {
            // After one order, "and yesterday?" can only mean the list, because it has no order number
            AdminTopic topic = earlierTopic == AdminTopic.ORDER ? AdminTopic.ORDERS : earlierTopic;
            return create(topic, true, getOthers(found, topic), text, today);
        }
        AdminTopic list = price == null ? null : findListWithPrice(text, best.topic());
        if (list != null) {
            return create(list, true, getOthers(found, list), text, today);
        }
        if (price != null && isAboutProducts(text, best)) {
            return create(AdminTopic.PRODUCTS, true, getOthers(found, AdminTopic.PRODUCTS), text, today);
        }
        if (best.similarity() < SURE && SIZE.matcher(text).find() && !isHowTo(text)) { // "rice 5 kg"
            return create(AdminTopic.PRODUCTS, true, getOthers(found, AdminTopic.PRODUCTS), text, today);
        }
        if (price == null && isOnlyAName(question, best, today)) {
            boolean hasPrice = PriceFinder.find(question, true) != null; // "rice below 100"
            return create(hasPrice ? AdminTopic.PRODUCTS : AdminTopic.SEARCH, true, AFTER_SEARCH, text, today);
        }
        return create(best.topic(), best.similarity() >= SURE, getOthers(found, best.topic()), text, today);
    }

    /** "Orders with a total above 1000" sounds like the sales, but the sales have no price. Null: the first topic is right. */
    private AdminTopic findListWithPrice(String text, AdminTopic best) {
        if (!UNSURE_WITH_PRICE.contains(best)) return null;
        if (PAYMENTS.matcher(text).find()) return AdminTopic.PAYMENTS;
        if (ORDERS.matcher(text).find()) return AdminTopic.ORDERS;
        return RETURNS.matcher(text).find() ? AdminTopic.RETURNS : null;
    }

    /** Then "Is there any soap under 50?" has a price, but "Did the visits go above 500?" has none. */
    private boolean isMaybeAboutProducts(String question, FoundTopic best, AdminTopic earlierTopic) {
        return best.topic() == AdminTopic.STOCK || best.topic() == AdminTopic.PRODUCTS
                || earlierTopic != null && (WITH_PRICE.contains(earlierTopic) || earlierTopic == AdminTopic.SEARCH)
                && question.split("\\s+").length <= SHORT_QUESTION;
    }

    /** A question with a price. "How many products are below 150 rupees?" sounds like the stock, but that list has no prices. */
    private boolean isAboutProducts(String text, FoundTopic best) {
        return best.topic() == AdminTopic.STOCK || !OTHER_THING_WITH_PRICE.matcher(text).find();
    }

    /** "below 500 rupees?" after a question about orders means the orders. But "soap below 50?" is something new. */
    private boolean isOnlyPrice(Price price) {
        return price != null && price.rest().chars().noneMatch(Character::isLetter);
    }

    /** "rice", "Ravi Kumar" or "show me rice". The website then looks in the products and in the customers. */
    private boolean isOnlyAName(String question, FoundTopic best, LocalDate today) {
        String word = searchWords.find(question, true);
        if (word.isEmpty() || isHowTo(question) || PeriodFinder.find(question, today) != null) {
            return false;
        }
        int words = question.strip().split("\\s+").length;
        boolean hasNoOtherWords = words == word.split(" ").length;
        return hasNoOtherWords || best.similarity() < SURE && words <= SHORT_QUESTION;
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
        Price price = PriceFinder.find(text, WITH_PRICE.contains(topic));
        boolean isHowTo = isHowTo(text);
        String withoutSize = SIZE.matcher(price == null ? text : price.rest()).replaceAll(" ");
        String word = WITH_SEARCH.contains(topic) ? searchWords.find(withoutSize, WITH_CATEGORIES.contains(topic)) : "";
        String status = isHowTo ? null : AdminStatusFinder.find(topic, text); // "block Ravi" does not ask for blocked customers
        boolean usesNumber = period != null || price != null && (price.min() != null || price.max() != null)
                || topic == AdminTopic.REVIEWS && status != null; // "2 stars"
        return new AdminQuestion(topic, isSure, others, isHowTo,
                period == null ? null : period.from(),
                period == null ? null : period.to(),
                status,
                price == null ? null : price.min(),
                price == null ? null : price.max(),
                price == null ? null : price.order(),
                word,
                isHowTo || !WITH_SEARCH.contains(topic) ? null : findUnusedNumber(text, word, usesNumber));
    }

    /** "Which products have less than 5 in stock?" -> "5". No list can filter it, and the admin must know that. */
    private String findUnusedNumber(String text, String word, boolean usesNumber) {
        Matcher size = SIZE.matcher(text);
        if (size.find()) {
            return size.group(1);
        }
        if (usesNumber) {
            return null;
        }
        return NUMBER.matcher(text).results()
                .map(number -> number.group().replaceAll("[.,]+$", ""))
                .filter(number -> !word.contains(number))
                .findFirst().orElse(null);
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
