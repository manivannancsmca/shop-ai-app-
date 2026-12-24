package com.shop.commercemcp.api;

import com.shop.commercemcp.application.OrderClient;
import com.shop.commercemcp.domain.Order;
import com.shop.commercemcp.infrastructure.McpConfig;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpModernRequestContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * There is no input for a customer id. A model can be tricked to ask for the orders of somebody else,
 * so we do not give it the possibility: the customer always comes from the token.
 */
@Component
public class OrderTool {

    private static final Pattern ORDER_NUMBER = Pattern.compile("KD-(\\d{1,18})", Pattern.CASE_INSENSITIVE);

    public record OrderList(List<Order> orders) {
    }

    private final OrderClient orderClient;

    public OrderTool(OrderClient orderClient) {
        this.orderClient = orderClient;
    }

    @McpTool(name = "get_my_orders", generateOutputSchema = true,
            description = "Reads the last 5 orders of the signed-in customer, or one order, with the status.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false,
                    idempotentHint = true, openWorldHint = false))
    public OrderList getMyOrders(
            @McpToolParam(required = false, description = "For example KD-10001. Empty: the last orders")
            String orderNumber,
            McpModernRequestContext context) {
        String customerToken = McpConfig.getLogin(context.context()).getTokenValue();
        if (orderNumber == null || orderNumber.isBlank()) {
            return new OrderList(orderClient.findLastOrders(customerToken));
        }
        Matcher number = ORDER_NUMBER.matcher(orderNumber.strip());
        if (!number.matches()) {
            return new OrderList(List.of());
        }
        return new OrderList(orderClient.findOrder(customerToken, Long.parseLong(number.group(1))));
    }
}
