# Let the AI read the orders of the customer

`POST /mcp`, tool `get_my_orders`

Reads the last 5 orders of the customer, or one order. There is no input for a customer id, and that is on purpose: a
model can be tricked to ask for the orders of somebody else. The customer always comes from the token.

| | |
|---|---|
| Who can call it | Only `ai-assistant-service`, for a customer. The token must have the audience `commerce-mcp` and the role `CUSTOMER`. The token of the browser does not work here |
| Called from | [McpCommerceClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/McpCommerceClient.java) `getMyOrders` in `ai-assistant-service` |
| Service | `commerce-mcp-server` (8202), no database. It asks `identity-service` and `order-service` |
| Limit | None, it does not go through the gateway |

## Request

A tool is not a REST API. The caller sends a JSON-RPC message with the method `tools/call`. The MCP library writes the
message and the headers for us, and it asks for the list of tools (`tools/list`) first.

| Where | Name | Rule |
|---|---|---|
| Header | `Authorization` | `Bearer eyJ...`, the token from [the token exchange](../identity-service/post-internal-token-exchange.md) |
| Header | `Mcp-Method`, `Mcp-Name` | `tools/call` and `get_my_orders` |
| Header | `MCP-Protocol-Version` | `2026-07-28` |
| Header | `Accept` | `application/json, text/event-stream` |
| Body | `arguments.orderNumber` | Optional, for example `KD-10001`, also in small letters. Without it: the last 5 orders. Another format gives an empty list |

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "method": "tools/call",
  "params": {
    "name": "get_my_orders",
    "arguments": {
      "orderNumber": "KD-10001"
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
    A->>R: POST /mcp, tools/call get_my_orders
    alt This caller may not use the tool
        R-->>A: 400, unknown tool
    end
    R->>T: getMyOrders(orderNumber)
    alt The order number has a wrong format
        T-->>A: 200 with an empty list
    end
    T->>H: findOrder or findLastOrders
    H->>I: POST /internal/token-exchange
    I-->>H: A new token for this customer, only for order-service
    alt With an order number
        H->>O: GET /api/orders/{id}
    else Without
        H->>O: GET /api/orders, page 0, size 5
    end
    H->>H: Take only the fields we need, and explain the status
    R-->>A: 200 with the orders
```

We never send a token that we received to another service. So there is a
[token exchange](../identity-service/post-internal-token-exchange.md) before each call of `order-service`. The two APIs
there are [one order](../order-service/get-orders-id.md) and [my orders](../order-service/get-orders.md).

## Answer

`200 OK`, the newest order first:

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
      "orders": [
        {
          "id": 10001,
          "orderNumber": "KD-10001",
          "status": "SHIPPED",
          "statusMeaning": "The parcel is on the way to the customer. It is not delivered yet.",
          "statusSince": "2026-12-27T08:00:00Z",
          "placedAt": "2026-12-26T10:30:00Z",
          "items": [
            {
              "name": "Whole Wheat Bread",
              "quantity": 2
            }
          ],
          "total": 90.0,
          "currency": "INR",
          "courier": "Example Courier",
          "trackingNumber": "EX123456"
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
| `statusMeaning` | The status in simple words, because a model does not know our status names |
| `courier`, `trackingNumber` | Missing until the order is shipped |
| `deliveryTime` | Only if the customer chose a time, for example "Tuesday, 29 December, 10 am to 1 pm" |

There is no name and no address. The list is empty if the customer has no orders, if there is no such order, or if it
belongs to somebody else.

If a tool fails, the HTTP status is still `200`. The caller must look at `isError`:

| Status | Code | When |
|---|---|---|
| 200 | `isError: true` | "The orders are not available now.": `identity-service` or `order-service` does not answer, or answers with another error |
| 200 | `isError: true` | "Invalid arguments": the input has the wrong type |
| 400 | `-32602` | "Unknown tool": there is no such tool, or this caller may not use it |

## After the answer

The server writes a line with `AUDIT` to its log and sends the event `ToolCalled` directly to Kafka, see
[Events](../events.md). The admin sees it in
[the list of tool calls](../ai-governance-service/get-admin-ai-tool-calls.md). The inputs are not in it, only a hash
of them. A call with a missing or wrong input is not written down, because our code does not run then.

## Read the code

1. [CapabilityRepository](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/CapabilityRepository.java) `find`, `callAndLog`
2. [OrderTool](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/api/OrderTool.java) `getMyOrders`
3. [HttpOrderClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpOrderClient.java) `findLastOrders`, `findOrder`
4. [TokenExchangeClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/TokenExchangeClient.java) `exchange`
5. [capabilities.yml](../../../services/commerce-mcp-server/src/main/resources/capabilities.yml)
