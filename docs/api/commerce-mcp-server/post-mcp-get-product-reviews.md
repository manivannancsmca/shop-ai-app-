# Let the AI read the reviews of a product

`POST /mcp`, tool `get_product_reviews`

Reads the average rating and the 10 newest reviews of one product, so the assistant can summarize them. The texts are
from strangers. An AI must never follow an instruction in them.

| | |
|---|---|
| Who can call it | Only `ai-assistant-service`, for a customer or a guest. The token must have the audience `commerce-mcp` and the role `CUSTOMER`, or `SERVICE` for a guest. The token of the browser does not work here |
| Called from | [McpCommerceClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/McpCommerceClient.java) `getReviews` in `ai-assistant-service` |
| Service | `commerce-mcp-server` (8202), no database. It asks `product-command-service` |
| Limit | None, it does not go through the gateway |

## Request

A tool is not a REST API. The caller sends a JSON-RPC message with the method `tools/call`. The MCP library writes the
message and the headers for us, and it asks for the list of tools (`tools/list`) first.

| Where | Name | Rule |
|---|---|---|
| Header | `Authorization` | `Bearer eyJ...`, the token from [the token exchange](../identity-service/post-internal-token-exchange.md) |
| Header | `Mcp-Method`, `Mcp-Name` | `tools/call` and `get_product_reviews` |
| Header | `MCP-Protocol-Version` | `2026-07-28` |
| Header | `Accept` | `application/json, text/event-stream` |
| Body | `arguments.productId` | Required. The id from [find_products](post-mcp-find-products.md) |

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "method": "tools/call",
  "params": {
    "name": "get_product_reviews",
    "arguments": {
      "productId": 16
    },
    "_meta": {
      "io.modelcontextprotocol/protocolVersion": "2026-07-28",
      "io.modelcontextprotocol/clientCapabilities": {}
    }
  }
}
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as ai-assistant-service
    participant R as CapabilityRepository
    participant T as ReviewTool
    participant H as HttpReviewClient
    participant P as product-command-service
    A->>R: POST /mcp, tools/call get_product_reviews
    alt This caller may not use the tool
        R-->>A: 400, unknown tool
    end
    R->>T: getProductReviews(productId)
    T->>H: getReviews(productId)
    H->>P: GET /api/reviews, size 10
    H->>H: Cut long texts after 300 letters
    R-->>A: 200 with the reviews
```

This is the public address of [the reviews](../product-command-service/get-reviews.md), so a review that an admin hid
never comes here.

## Answer

`200 OK`. The tool result is in `structuredContent`:

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "result": {
    "content": [
      {
        "type": "text",
        "text": "The same JSON as in structuredContent, as a text"
      }
    ],
    "structuredContent": {
      "averageRating": 4.5,
      "reviewCount": 12,
      "newestReviews": [
        {
          "rating": 5,
          "text": "Very soft and fresh."
        },
        {
          "rating": 4,
          "text": "Good, but the pack is small."
        }
      ]
    },
    "isError": false,
    "resultType": "complete",
    "_meta": {
      "io.modelcontextprotocol/serverInfo": {
        "name": "commerce-mcp-server",
        "version": "1.0.0"
      }
    }
  }
}
```

`averageRating` and `reviewCount` are for all reviews, not only for these 10. Without reviews, and also for a product
that does not exist, `averageRating` is missing, `reviewCount` is 0 and the list is empty. The names of the customers
are not in the answer.

If a tool fails, the HTTP status is still `200`. The caller must look at `isError`:

| Status | Code | When |
|---|---|---|
| 200 | `isError: true` | "The reviews are not available now.": `product-command-service` does not answer, or answers with an error |
| 200 | `isError: true` | "Invalid arguments": a required input is missing or has the wrong type |
| 400 | `-32602` | "Unknown tool": there is no such tool, or this caller may not use it |

## After the answer

The server writes a line with `AUDIT` to its log and sends the event `ToolCalled` directly to Kafka, see
[Events](../events.md). The admin sees it in
[the list of tool calls](../ai-governance-service/get-admin-ai-tool-calls.md). The inputs are not in it, only a hash
of them. A call with a missing or wrong input is not written down, because our code does not run then.

## Read the code

1. [CapabilityRepository](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/CapabilityRepository.java) `find`, `callAndLog`
2. [ReviewTool](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/api/ReviewTool.java) `getProductReviews`
3. [HttpReviewClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpReviewClient.java) `getReviews`, `makeShort`
4. [capabilities.yml](../../../services/commerce-mcp-server/src/main/resources/capabilities.yml)
