package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.ComparisonRow;
import com.shop.assistant.domain.Product;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * "Compare fresh milk and toned milk". All facts are in our database, so our code writes the answer and not the model:
 * this is faster, and it cannot invent a price. In our tests the model compared rice with rice flour.
 */
@Service
public class CompareAnswerService {

    private static final String PACK = "Pack"; // the attribute with the size, for example "500 g"
    private static final BigDecimal HALF = new BigDecimal("0.5");
    private static final int LONGEST_NAME = 40; // letters. We repeat only a short text of the customer

    private final ProductFinder productFinder;
    private final CommerceClient commerceClient;

    public CompareAnswerService(ProductFinder productFinder, CommerceClient commerceClient) {
        this.productFinder = productFinder;
        this.commerceClient = commerceClient;
    }

    /** Returns null if we do not know the products, for example for "the difference between return and exchange". */
    public Answer answer(Customer customer, String chatId, CompareQuestion question) {
        List<String> parts = question.parts();
        if (parts.isEmpty()) {
            List<Product> last = productFinder.findLastProducts(customer, chatId);
            return last.size() < 2 ? null : compare(last.stream().limit(question.count()).toList());
        }
        if (parts.size() == 1) {
            return answerForKind(findKind(customer, question), question);
        }
        List<String> compared = parts.stream().limit(CompareQuestion.MAX_PRODUCTS).toList();
        Map<Integer, Product> found = findEach(customer, chatId, compared);
        if (!question.isClear() && found.entrySet().stream().anyMatch(entry -> !isMeant(entry.getValue(), compared.get(entry.getKey())))) {
            return null;
        }
        if (found.size() >= 2 && found.size() == compared.size()) {
            Answer answer = compare(found.values());
            return parts.size() == compared.size() ? answer : Answer.withComparison("I can compare up to "
                    + CompareQuestion.MAX_PRODUCTS + " products. " + answer.text(), answer.products(), answer.comparison());
        }
        if (found.isEmpty() || !question.isClear()) {
            return null;
        }
        return saysWhatIsMissing(compared, found);
    }

    /** "Which is better for biryani, rice or water?" The customer does not mean our "Steel Water Bottle". */
    private static boolean isMeant(Product product, String part) {
        return part.equals(CompareQuestion.LAST_PRODUCT) || ProductWords.startsOrEndsWithWordOf(product.name(), part);
    }

    /** "Compare your teas" */
    private Answer answerForKind(List<Product> products, CompareQuestion question) {
        if (products.size() >= 2) {
            return compare(products);
        }
        if (products.isEmpty() || !question.isClear()) {
            return null;
        }
        return Answer.withProducts("We have only one product like this: " + products.getFirst().name()
                + ". So there is nothing to compare.", products);
    }

    private Answer saysWhatIsMissing(List<String> parts, Map<Integer, Product> found) {
        List<String> missing = IntStream.range(0, parts.size()).filter(i -> !found.containsKey(i)).mapToObj(parts::get).toList();
        if (missing.stream().anyMatch(part -> part.length() > LONGEST_NAME)) {
            return null; // this is no name of a product
        }
        String text = "I did not find " + joinWith(missing.stream().map(part -> '"' + part + '"').toList(), " or ")
                + " in our shop, so I cannot compare it.";
        List<Product> products = List.copyOf(found.values());
        if (products.size() == 1) {
            return Answer.withProducts(text + " Here is " + products.getFirst().name() + ".", products);
        }
        Answer answer = compare(products);
        return Answer.withComparison(text + "\n" + answer.text(), products, answer.comparison());
    }

    /**
     * The last word of a name says what it is: "Basmati Rice" is rice, but "Rice Flour" is not. Some names are different
     * ("Brown Eggs Family Box"), so we also take the others from the same category.
     */
    private List<Product> findKind(Customer customer, CompareQuestion question) {
        String kind = question.parts().getFirst();
        List<Product> products = commerceClient.findProducts(customer.token(), kind, null, PriceLimit.find(question.question()));
        List<Product> named = products.stream().filter(product -> ProductWords.hasAllWords(product.name(), kind)).toList();
        if (named.isEmpty()) {
            named = products.stream().filter(product -> ProductWords.hasAllWords(product.category(), kind)).toList();
        }
        List<String> categories = named.stream().filter(product -> ProductWords.endsWith(product.name(), kind))
                .map(Product::category).toList();
        return named.stream()
                .filter(product -> categories.isEmpty() || categories.contains(product.category()))
                .limit(question.count())
                .toList();
    }

    /** The number is the place in the question. A place is missing if we do not have this product. */
    private Map<Integer, Product> findEach(Customer customer, String chatId, List<String> parts) {
        // "milk and fresh milk": the longer name is clear, so we look for it first, and "milk" gets another product
        List<Integer> longestFirst = IntStream.range(0, parts.size()).boxed()
                .sorted(Comparator.comparing(i -> -parts.get(i).split(" ").length)).toList();
        Map<Integer, Product> found = new TreeMap<>();
        for (int i : longestFirst) {
            List<Product> products = findProducts(customer, chatId, parts.get(i), parts.getLast());
            products.stream().filter(product -> !found.containsValue(product)).findFirst()
                    .ifPresent(product -> found.put(i, product));
        }
        return found;
    }

    private List<Product> findProducts(Customer customer, String chatId, String part, String lastPart) {
        if (part.equals(CompareQuestion.LAST_PRODUCT)) {
            return productFinder.findLastProducts(customer, chatId);
        }
        if (!part.contains(" ") && lastPart.contains(" ")) {
            // "fresh and toned milk" means "fresh milk". Only "fresh" would find the tomatoes
            List<Product> products = findByName(customer, part + lastPart.substring(lastPart.lastIndexOf(' ')));
            if (!products.isEmpty()) {
                return products;
            }
        }
        return findByName(customer, part);
    }

    /** "Assam tea" is one product. For "tea" the best one comes first, and a name with "tea" at the end is better. */
    private List<Product> findByName(Customer customer, String name) {
        return commerceClient.findProducts(customer.token(), name, null, null).stream()
                .filter(product -> ProductWords.hasAllWords(product.brand() + " " + product.name(), name))
                .sorted(Comparator.comparing((Product product) -> !product.name().equalsIgnoreCase(name))
                        .thenComparing(product -> !ProductWords.endsWith(product.name(), name)))
                .toList();
    }

    private Answer compare(Collection<Product> found) {
        List<Product> products = List.copyOf(found);
        List<PackSize> sizes = products.stream().map(product -> PackSize.find(product.attributes().get(PACK))).toList();
        boolean sameUnit = sizes.stream().allMatch(size -> size != null && size.unit().equals(sizes.getFirst().unit()));
        boolean samePack = products.stream().map(product -> product.attributes().get(PACK)).distinct().count() == 1;

        List<ComparisonRow> rows = new ArrayList<>();
        rows.add(row("Price", products, product -> writePrice(product.price())));
        if (products.stream().anyMatch(product -> product.attributes().containsKey(PACK))) {
            rows.add(row(PACK, products, product -> product.attributes().getOrDefault(PACK, "-")));
        }
        String text = "Here are " + joinWith(getNames(products), " and ") + " side by side.\n";
        if (sameUnit && !samePack) {
            Amount amount = Amount.choose(sizes);
            List<BigDecimal> prices = IntStream.range(0, products.size())
                    .mapToObj(i -> amount.getPrice(products.get(i).price(), sizes.get(i))).toList();
            rows.add(new ComparisonRow("Price for " + amount.name(),
                    prices.stream().map(CompareAnswerService::writePrice).toList()));
            text += writeLowest("for the same amount", products, prices, " for " + amount.name());
        } else {
            text += writeLowest("", products, products.stream().map(Product::price).toList(), "");
            if (!samePack) {
                text += " But the packs are different, so please look at the size too.";
            }
        }
        rows.add(row("Stock", products, CompareAnswerService::writeStock));
        rows.add(row("Rating", products, CompareAnswerService::writeRating));
        rows.add(row("Brand", products, Product::brand));
        products.stream().flatMap(product -> product.attributes().keySet().stream())
                .filter(title -> !title.equals(PACK))
                .collect(Collectors.toCollection(TreeSet::new))
                .forEach(title -> rows.add(row(title, products, product -> product.attributes().getOrDefault(title, "-"))));
        rows.add(row("Good to know", products, Product::description));
        return Answer.withComparison(text + writeBestRating(products) + writeOutOfStock(products), products, rows);
    }

    private static ComparisonRow row(String title, List<Product> products, Function<Product, String> value) {
        return new ComparisonRow(title, products.stream().map(value).toList());
    }

    /** Without "is" or "are", because a name can be "Red Apples" or "Curd". */
    private static String writeLowest(String when, List<Product> products, List<BigDecimal> prices, String amount) {
        BigDecimal lowest = prices.stream().min(Comparator.naturalOrder()).orElseThrow();
        List<Product> cheapest = IntStream.range(0, products.size())
                .filter(i -> prices.get(i).compareTo(lowest) == 0).mapToObj(products::get).toList();
        String price = writePrice(lowest) + amount + ".";
        String title = when.isEmpty() ? "price" : "price " + when;
        return cheapest.size() == products.size()
                ? "They have the same " + title + ": " + price
                : "Lowest " + title + ": " + joinWith(getNames(cheapest), " and ") + ", " + price;
    }

    /** Only if there is something to compare: two products with stars, and one is better. */
    private static String writeBestRating(List<Product> products) {
        List<Double> ratings = products.stream().map(Product::averageRating).filter(Objects::nonNull)
                .sorted(Comparator.reverseOrder()).toList();
        if (ratings.size() < 2 || ratings.get(0).equals(ratings.get(1))) {
            return "";
        }
        Product best = products.stream().filter(product -> ratings.getFirst().equals(product.averageRating())).findFirst().orElseThrow();
        return "\nBest rating: " + best.name() + ", " + writeNumber(best.averageRating()) + " out of 5 stars.";
    }

    private static String writeOutOfStock(List<Product> products) {
        List<Product> gone = products.stream().filter(product -> product.available() == 0).toList();
        return gone.isEmpty() ? "" : "\nOut of stock: " + joinWith(getNames(gone), " and ") + ".";
    }

    /** The same words as in StockText.jsx. */
    private static String writeStock(Product product) {
        if (product.available() == 0) {
            return "Out of stock";
        }
        return product.available() < 5 ? "Only " + product.available() + " left" : "In stock";
    }

    private static String writeRating(Product product) {
        if (product.averageRating() == null) {
            return "No reviews yet";
        }
        return writeNumber(product.averageRating()) + " out of 5 (" + product.reviewCount()
                + (product.reviewCount() == 1 ? " review)" : " reviews)");
    }

    private static String writeNumber(double number) {
        return BigDecimal.valueOf(number).stripTrailingZeros().toPlainString();
    }

    /** "₹1,165.50", but "₹56" and not "₹56.00" */
    private static String writePrice(BigDecimal price) {
        return "₹" + String.format(Locale.ROOT, "%,.2f", price).replace(".00", "");
    }

    private static List<String> getNames(List<Product> products) {
        return products.stream().map(Product::name).toList();
    }

    private static String joinWith(List<String> names, String lastWord) {
        return names.size() == 1 ? names.getFirst()
                : String.join(", ", names.subList(0, names.size() - 1)) + lastWord + names.getLast();
    }

    /** For small packs of spices, the price for 100 g is easier to understand than the price for 1 kg. */
    private record Amount(String name, BigDecimal size) {

        static Amount choose(List<PackSize> sizes) {
            String unit = sizes.getFirst().unit();
            boolean isSmall = sizes.stream().allMatch(size -> size.amount().compareTo(HALF) <= 0);
            if (isSmall && (unit.equals("kg") || unit.equals("L"))) {
                return new Amount(unit.equals("kg") ? "100 g" : "100 ml", new BigDecimal("0.1"));
            }
            return new Amount("1 " + unit, BigDecimal.ONE);
        }

        BigDecimal getPrice(BigDecimal price, PackSize pack) {
            return price.multiply(size).divide(pack.amount(), 2, RoundingMode.HALF_UP);
        }
    }
}
