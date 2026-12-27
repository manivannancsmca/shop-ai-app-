# Let the AI search our products

`POST /mcp`, tool `find_products`

Finds up to 4 products with price, stock and rating. The assistant uses it before it answers a question about products,
so the facts come from our shop and not from the AI model.

| | |
|---|---|
| Who can call it | Only `ai-assistant-service`, for a customer or a guest. The token must have the audience `commerce-mcp` and the role `CUSTOMER`, or `SERVICE` for a guest. The token of the browser does not work here |
| Called from | [McpCommerceClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/McpCommerceClient.java) `findProducts` in `ai-assistant-service` |
| Service | `commerce-mcp-server` (8202), no database. It asks three other services |
| Limit | None, it does not go through the gateway |

## Request

A tool is not a REST API. The caller sends a JSON-RPC message with the method `tools/call`. The MCP library writes the
message and the headers for us, and it asks for the list of tools (`tools/list`) first.

| Where | Name | Rule |
|---|---|---|
| Header | `Authorization` | `Bearer eyJ...`, the token from [the token exchange](../identity-service/post-internal-token-exchange.md) |
| Header | `Mcp-Method`, `Mcp-Name` | `tools/call` and `find_products` |
| Header | `MCP-Protocol-Version` | `2026-07-28` |
| Header | `Accept` | `application/json, text/event-stream` |
| Body | `arguments.text` | Optional. Search words: a name, a brand or a feature |
| Body | `arguments.category` | Optional. The exact name of a category, for example `Bakery`. This server does not check it |
| Body | `arguments.maxPrice` | Optional. The highest price in rupees |

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "method": "tools/call",
  "params": {
    "name": "find_products",
    "arguments": {
      "text": "bread",
      "category": "Bakery",
      "maxPrice": 100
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
    participant T as ProductTool
    participant H as HttpProductClient
    participant Q as product-query-service
    participant I as inventory-service
    participant P as product-command-service
    A->>R: POST /mcp, tools/call find_products
    alt This caller may not use the tool
        R-->>A: 400, unknown tool
    end
    R->>T: findProducts(text, category, maxPrice)
    T->>H: findProducts(text, category, maxPrice)
    H->>Q: GET /api/search/products, size 4
    alt Nothing found
        H-->>A: 200 with an empty list
    end
    H->>I: GET /api/stock for these products
    H->>P: GET /api/reviews/ratings for these products
    opt The ratings do not work
        H->>H: Go on without ratings
    end
    R-->>A: 200 with the products
```

The three calls are public addresses and need no token, so an AI never sees more than a customer:
[search](../product-query-service/get-search-products.md), [stock](../inventory-service/get-stock.md) and
[ratings](../product-command-service/get-reviews-ratings.md). Each service has 4 seconds to answer.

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
      "products": [
        {
          "id": 16,
          "name": "Whole Wheat Bread",
          "description": "Soft bread, baked every morning.",
          "brand": "Kadai Bakery",
          "category": "Bakery",
          "price": 45.0,
          "currency": "INR",
          "attributes": {
            "weight": "400 g"
          },
          "available": 10,
          "averageRating": 4.5,
          "reviewCount": 12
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

| Field | Meaning |
|---|---|
| `description` | Not more than 500 letters, then "..." |
| `available` | The public number, 0 to 10. `10` means 10 or more |
| `averageRating` | Missing if there are no reviews, or if the ratings do not work now. Then `reviewCount` is 0 |

If a tool fails, the HTTP status is still `200`. The caller must look at `isError`:

| Status | Code | When |
|---|---|---|
| 200 | `isError: true` | "The product search is not available now.": the search or the stock does not answer, or refuses the input |
| 200 | `isError: true` | "Invalid arguments": an input has the wrong type |
| 400 | `-32602` | "Unknown tool": there is no such tool, or this caller may not use it |

## After the answer

The server writes a line with `AUDIT` to its log and sends the event `ToolCalled` directly to Kafka, see
[Events](../events.md). The admin sees it in
[the list of tool calls](../ai-governance-service/get-admin-ai-tool-calls.md). The inputs are not in it, only a hash
of them. A call with a missing or wrong input is not written down, because our code does not run then.

## Read the code

1. [CapabilityRepository](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/CapabilityRepository.java) `find`, `callAndLog`
2. [ProductTool](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/api/ProductTool.java) `findProducts`
3. [HttpProductClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpProductClient.java) `findProducts`, `search`, `addStockAndRating`
4. [HttpReviewClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpReviewClient.java) `getRatings`
5. [capabilities.yml](../../../services/commerce-mcp-server/src/main/resources/capabilities.yml)
