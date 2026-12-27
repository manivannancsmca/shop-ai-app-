package com.shop.assistant.infrastructure;

import com.shop.assistant.application.CommerceClient;
import com.shop.assistant.application.ServiceUnavailableException;
import com.shop.assistant.domain.Order;
import com.shop.assistant.domain.OrderReturn;
import com.shop.assistant.domain.PreparedOrder;
import com.shop.assistant.domain.Product;
import com.shop.assistant.domain.ProductReviews;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import io.modelcontextprotocol.modern.client.transport.McpHttpRequestCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Calls the tools of commerce-mcp-server with the MCP protocol. */
@Component
public class McpCommerceClient implements CommerceClient {

    private static final String TOKEN = "token";
    private static final String NOT_AVAILABLE = "We cannot read our products and orders now. Please try again.";

    private record ProductList(List<Product> products) {
    }

    private record OrderList(List<Order> orders) {
    }

    private record ReturnList(List<OrderReturn> returns) {
    }

    private final HttpClientMcpTransport transport;
    private final TokenExchangeClient tokenExchangeClient;
    private final ServiceTokenClient serviceTokenClient;
    private final JsonMapper jsonMapper;

    public McpCommerceClient(@Value("${services.commerce-mcp.url}") String url,
                             TokenExchangeClient tokenExchangeClient, ServiceTokenClient serviceTokenClient,
                             JsonMapper jsonMapper) {
        this.transport = HttpClientMcpTransport.builder(url)
                .connectTimeout(Duration.ofSeconds(1))
                // Runs before every HTTP call. The token comes from the context of the client in call(...)
                .requestCustomizer(McpHttpRequestCustomizer.fromSync((request, headers, context) ->
                        headers.set("Authorization", "Bearer " + context.get(TOKEN))))
                .build();
        this.tokenExchangeClient = tokenExchangeClient;
        this.serviceTokenClient = serviceTokenClient;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public List<Product> findProducts(String customerToken, String text, String category, BigDecimal maxPrice) {
        Map<String, Object> input = new HashMap<>();
        input.put("text", text);
        input.put("category", category);
        input.put("maxPrice", maxPrice);
        return call(customerToken, "find_products", input, ProductList.class).products();
    }

    @Override
    public List<Product> findMatches(String customerToken, Long productId) {
        Map<String, Object> input = new HashMap<>();
        input.put("productId", productId);
        return call(customerToken, "find_matching_products", input, ProductList.class).products();
    }

    @Override
    public ProductReviews getReviews(String customerToken, Long productId) {
        Map<String, Object> input = new HashMap<>();
        input.put("productId", productId);
        return call(customerToken, "get_product_reviews", input, ProductReviews.class);
    }

    @Override
    public List<Order> getMyOrders(String customerToken, String orderNumber) {
        Map<String, Object> input = new HashMap<>();
        input.put("orderNumber", orderNumber);
        return call(customerToken, "get_my_orders", input, OrderList.class).orders();
    }

    @Override
    public List<OrderReturn> getMyReturns(String customerToken) {
        return call(customerToken, "get_my_returns", new HashMap<>(), ReturnList.class).returns();
    }

    @Override
    public PreparedOrder prepareOrder(String customerToken, Long productId, int quantity) {
        Map<String, Object> input = new HashMap<>();
        input.put("productId", productId);
        input.put("quantity", quantity);
        return call(customerToken, "prepare_order", input, PreparedOrder.class);
    }

    private <T> T call(String customerToken, String tool, Map<String, Object> input, Class<T> type) {
        input.values().removeIf(value -> value == null); // send only what we have
        CallToolResult result;
        try {
            // For a guest we ask in our own name. capabilities.yml says what this token may do
            String token = customerToken == null ? serviceTokenClient.getToken() : customerToken;
            McpTransportContext context = McpTransportContext.create(Map.of(TOKEN, tokenExchangeClient.exchange(token)));
            // A client is a small object. Every call gets its own, so the tokens of two customers never mix
            McpSyncClient client = McpClient.sync(transport)
                    .transportContextProvider(() -> context)
                    .callTimeout(Duration.ofSeconds(8))
                    .build();
            result = client.tool(tool).arguments(input).call();
        } catch (RuntimeException exception) {
            // The server is not running, it was too slow, or it does not offer the tool
            throw new ServiceUnavailableException(NOT_AVAILABLE, exception);
        }
        if (Boolean.TRUE.equals(result.isError())) {
            throw new ServiceUnavailableException(NOT_AVAILABLE,
                    new IllegalStateException(tool + " failed: " + result.content()));
        }
        return jsonMapper.convertValue(result.structuredContent(), type);
    }
}
