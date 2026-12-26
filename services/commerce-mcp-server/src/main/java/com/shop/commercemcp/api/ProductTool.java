package com.shop.commercemcp.api;

import com.shop.commercemcp.application.ProductClient;
import com.shop.commercemcp.domain.Product;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** A tool is like a REST endpoint for an AI. The model reads the descriptions to decide how to use it. */
@Component
public class ProductTool {

    /** The result of a tool must be an object, not a list. */
    public record ProductList(List<Product> products) {
    }

    private final ProductClient productClient;

    public ProductTool(ProductClient productClient) {
        this.productClient = productClient;
    }

    @McpTool(name = "find_products", generateOutputSchema = true,
            description = "Finds up to 4 products of the shop with price, features, stock and customer rating.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false))
    public ProductList findProducts(
            @McpToolParam(required = false, description = "Search words: a name, a brand or a feature") String text,
            @McpToolParam(required = false, description = """
                    One of:
                    Fruits & Vegetables, Dairy & Eggs, Bakery, Meat & Seafood, Pantry & Staples,
                    Snacks & Chocolates, Beverages, Household Essentials, Frozen Food, Breakfast & Cereals,
                    Spices & Masala, Pulses & Beans, Flour & Sugar, Noodles & Pasta, Sauces & Spreads,
                    Pickles & Chutneys, Biscuits & Cookies, Indian Sweets, Tea & Coffee, Dry Fruits & Seeds,
                    Ready to Eat, Ice Cream & Desserts, Baby Care, Pet Care, Personal Care, Kitchen & Dining,
                    Paper & Party, Puja & Festival""") String category,
            @McpToolParam(required = false, description = "The highest price in rupees") BigDecimal maxPrice) {
        return new ProductList(productClient.findProducts(text, category, maxPrice));
    }

    @McpTool(name = "find_matching_products", generateOutputSchema = true,
            description = "Finds products that go well with one product. Our shop chose them. The list can be empty.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false))
    public ProductList findMatchingProducts(
            @McpToolParam(description = "The id of the product from find_products") Long productId) {
        return new ProductList(productClient.findMatches(productId));
    }
}
