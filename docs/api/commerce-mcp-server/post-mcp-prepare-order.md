# Let the AI prepare an order

`POST /mcp`, tool `prepare_order`

Makes an offer (a quote) for one product. It does not place the order and it reserves nothing. The customer must confirm
the offer on our website, because an AI never buys something alone.

| | |
|---|---|
| Who can call it | Only `ai-assistant-service`, for a customer. The token must have the audience `commerce-mcp` and the role `CUSTOMER`. The token of the browser does not work here |
| Called from | [McpCommerceClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/McpCommerceClient.java) `prepareOrder` in `ai-assistant-service` |
| Service | `commerce-mcp-server` (8202), no database. It asks `identity-service` and `order-service` |
| Limit | None, it does not go through the gateway |

## Request

A tool is not a REST API. The caller sends a JSON-RPC message with the method `tools/call`. The MCP library writes the
message and the headers for us, and it asks for the list of tools (`tools/list`) first.

| Where | Name | Rule |
|---|---|---|
| Header | `Authorization` | `Bearer eyJ...`, the token from [the token exchange](../identity-service/post-internal-token-exchange.md) |
| Header | `Mcp-Method`, `Mcp-Name` | `tools/call` and `prepare_order` |
| Header | `MCP-Protocol-Version` | `2026-07-28` |
| Header | `Accept` | `application/json, text/event-stream` |
| Body | `arguments.productId` | Required. The id from [find_products](post-mcp-find-products.md) |
| Body | `arguments.quantity` | Required, 1 to 10. Another number gives a `problem` in the answer |

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "method": "tools/call",
  "params": {
    "name": "prepare_order",
    "arguments": {
      "productId": 16,
      "quantity": 2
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
    participant T as OrderTool
    participant H as HttpOrderClient
    participant I as identity-service
    participant O as order-service
    A->>R: POST /mcp, tools/call prepare_order
    alt This caller may not use the tool
        R-->>A: 400, unknown tool
    end
    R->>T: prepareOrder(productId, quantity)
    alt The quantity is not 1 to 10
        T-->>A: 200 with a problem
    end
    T->>H: prepareOrder(token, productId, quantity)
    H->>I: POST /internal/token-exchange
    I-->>H: A new token for this customer, only for order-service
    H->>O: POST /api/quotes with the product and the quantity
    alt 409, for example not enough stock
        H-->>A: 200 with the text of order-service as problem
    end
    O-->>H: The quote, with price and address
    H->>H: Do not take the address
    R-->>A: 200 with the offer
```

We send no address, so [POST /api/quotes](../order-service/post-quotes.md) takes the address of the last order. The new
token works for a quote, but `order-service` refuses to place or cancel an order with it.

## Answer

`200 OK`. The offer is valid for 15 minutes:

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
      "quoteId": "3f8a2c1e-5b7d-4e9a-8c6f-1d2e3a4b5c6d",
      "total": 90.0,
      "currency": "INR",
      "expiresAt": "2026-12-27T09:30:00Z"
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

If the shop cannot make the offer, that is not an error of the tool. Then `structuredContent` has only a text for the
customer:

```json
{ "problem": "You can order 1 to 10 pieces of a product." }
```

A `problem` also comes if the customer never ordered before (no address), if the product is not for sale, or if there is
not enough stock.

If a tool fails, the HTTP status is still `200`. The caller must look at `isError`:

| Status | Code | When |
|---|---|---|
| 200 | `isError: true` | "We cannot prepare an order now.": `identity-service` or `order-service` does not answer, or answers with another error |
| 200 | `isError: true` | "Invalid arguments": a required input is missing or has the wrong type |
| 400 | `-32602` | "Unknown tool": there is no such tool, or this caller may not use it |

## After the answer

The server writes a line with `AUDIT` to its log and sends the event `ToolCalled` directly to Kafka, see
[Events](../events.md). The admin sees it in
[the list of tool calls](../ai-governance-service/get-admin-ai-tool-calls.md). The inputs are not in it, only a hash
of them. A call with a missing or wrong input is not written down, because our code does not run then.

## Read the code

1. [CapabilityRepository](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/CapabilityRepository.java) `find`, `callAndLog`
2. [OrderTool](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/api/OrderTool.java) `prepareOrder`
3. [HttpOrderClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpOrderClient.java) `prepareOrder`
4. [TokenExchangeClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/TokenExchangeClient.java) `exchange`
5. [PreparedOrder](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/domain/PreparedOrder.java) `withProblem`
6. [capabilities.yml](../../../services/commerce-mcp-server/src/main/resources/capabilities.yml)
