package com.shop.assistant.application;

import com.shop.assistant.domain.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The tools of the model. The model cannot call anything itself: it only answers "please call findProducts
 * with these values". Our code checks the values and calls find_products of commerce-mcp-server.
 * There are only tools that read, so the model can break nothing.
 *
 * We create a new object for every question. It remembers what was found, for the checks and the product cards.
 */
public class ProductTools {

    private static final Logger log = LoggerFactory.getLogger(ProductTools.class);

    private static final List<String> CATEGORIES =
            List.of("Fruits & Vegetables", "Dairy & Eggs", "Bakery", "Meat & Seafood", "Pantry & Staples",
                    "Snacks & Chocolates", "Beverages", "Household Essentials", "Frozen Food", "Breakfast & Cereals",
                    "Spices & Masala", "Pulses & Beans", "Flour & Sugar", "Noodles & Pasta", "Sauces & Spreads",
                    "Pickles & Chutneys", "Biscuits & Cookies", "Indian Sweets", "Tea & Coffee", "Dry Fruits & Seeds",
                    "Ready to Eat", "Ice Cream & Desserts", "Baby Care", "Pet Care", "Personal Care",
                    "Kitchen & Dining", "Paper & Party", "Puja & Festival");

    private final CommerceClient commerceClient;
    private final String customerToken;
    private final String question;
    private final List<Product> lastProducts;
    private final BigDecimal priceLimit;
    private final List<Product> found = new ArrayList<>();

    /** lastProducts: what "it" means in the question. Empty if the question does not say "it". */
    public ProductTools(CommerceClient commerceClient, String customerToken, String question,
                        List<Product> lastProducts) {
        this.commerceClient = commerceClient;
        this.customerToken = customerToken;
        this.question = question;
        this.lastProducts = lastProducts;
        this.priceLimit = PriceLimit.find(question);
    }

    // The model reads these descriptions to decide if and how it uses the tool
    @Tool(name = "findProducts", description = """
            Finds products of our shop with their price in rupees, features, stock and customer rating.
            Use it for every question about products, also to compare products or to check a price.""")
    public List<ProductForModel> findProducts(
            @ToolParam(required = false, description = """
                    One to three search words: a product name, a brand or a feature, for example "whole wheat".
                    Leave it empty to see all products of a category.""") String searchWords,
            @ToolParam(required = false, description = """
                    Exactly one of:
                    Fruits & Vegetables, Dairy & Eggs, Bakery, Meat & Seafood, Pantry & Staples,
                    Snacks & Chocolates, Beverages, Household Essentials, Frozen Food, Breakfast & Cereals,
                    Spices & Masala, Pulses & Beans, Flour & Sugar, Noodles & Pasta, Sauces & Spreads,
                    Pickles & Chutneys, Biscuits & Cookies, Indian Sweets, Tea & Coffee, Dry Fruits & Seeds,
                    Ready to Eat, Ice Cream & Desserts, Baby Care, Pet Care, Personal Care, Kitchen & Dining,
                    Paper & Party, Puja & Festival.
                    Leave it empty if you are not sure.""") String category) {

        log.info("The model searches: words={}, category={}. Price limit: {}", searchWords, category, priceLimit);

        List<Product> products = findNamedProducts();
        if (products.isEmpty()) {
            products = search(searchWords, category);
        }
        if (products.stream().noneMatch(product -> ProductWords.hasWordOf(product, question))) {
            // "How much is it?" In our tests the model often sent an empty search for this, or it searched for "pack"
            products = Stream.concat(lastProducts.stream(), products.stream()).distinct().toList();
        }
        if (lastProducts.isEmpty() && products.stream().noneMatch(product -> ProductWords.hasWordOf(product, question))) {
            // "I need eggs for a cake": in our tests the model looked in "Bakery", or it sent an empty search
            products = Stream.concat(findByOneWord().stream(), products.stream()).toList();
        }
        if (products.isEmpty() && !ProductFinder.asksIfWeHave(question)) {
            // "I need something to wash my clothes": only the description of the laundry liquid says "washing".
            // Not for "Do you sell washing machines?", because there the right answer is no
            products = find(question, null, priceLimit).stream()
                    .filter(product -> ProductWords.isDescribedBy(product, question))
                    .toList();
        }
        for (Product product : products) {
            if (!found.contains(product)) {
                found.add(product);
            }
        }
        return products.stream().map(ProductForModel::from).toList();
    }

    /** If the customer wrote the full name of a product, we do not need the search words of the model. */
    private List<Product> findNamedProducts() {
        return find(question, null, null).stream()
                .filter(product -> question.toLowerCase().contains(product.name().toLowerCase()))
                .toList();
    }

    /** The search by meaning always finds something, so one word of the name must be in the question. */
    private List<Product> findByOneWord() {
        return find(question, null, priceLimit).stream()
                .filter(product -> ProductWords.hasWordOf(product, question))
                .toList();
    }

    /** Models make mistakes, so we check the values like the input of a user. */
    private List<Product> search(String searchWords, String category) {
        boolean hasWords = searchWords != null && !searchWords.isBlank();
        String ourCategory = findCategory(category);

        if (ourCategory == null) {
            // No words and no category: this would find everything, and the model would think that it fits
            return hasWords ? find(searchWords, null, priceLimit) : List.of();
        }
        List<Product> products = find(hasWords ? searchWords : question, ourCategory, priceLimit);
        if (products.isEmpty()) {
            // No product has these words. Show what the category has
            products = find(null, ourCategory, priceLimit);
        }
        return products;
    }

    /** The model sometimes sends only the first word, or a strange sign after it: "Puja" means "Puja & Festival". */
    private static String findCategory(String category) {
        if (category == null) {
            return null;
        }
        String clean = category.replaceAll("[^A-Za-z& ]", "").strip().toLowerCase();
        return CATEGORIES.stream()
                .filter(name -> name.equalsIgnoreCase(clean) || name.toLowerCase().startsWith(clean + " "))
                .findFirst().orElse(null);
    }

    private List<Product> find(String text, String category, BigDecimal maxPrice) {
        return commerceClient.findProducts(customerToken, text, category, maxPrice);
    }

    public List<Product> getFound() {
        return found;
    }

    /** Only the fields the model needs. Fewer fields mean fewer tokens. */
    public record ProductForModel(String name, String description, String brand, String priceInRupees,
                                  Map<String, String> features, String stock, String rating) {

        static ProductForModel from(Product product) {
            String stock = "in stock";
            if (product.available() == 0) {
                stock = "out of stock";
            } else if (product.available() < 5) {
                stock = "only " + product.available() + " left";
            }
            return new ProductForModel(product.name(), product.description(), product.brand(),
                    product.price().stripTrailingZeros().toPlainString(), product.attributes(), stock, writeRating(product));
        }

        private static String writeRating(Product product) {
            if (product.averageRating() == null) {
                return "no reviews yet";
            }
            return product.averageRating() + " out of 5 stars, " + product.reviewCount() + " reviews";
        }
    }
}
