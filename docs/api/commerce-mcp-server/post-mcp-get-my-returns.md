# Let the AI read the returns of the customer

`POST /mcp`, tool `get_my_returns`

Reads the last 10 returns of the customer, with the status. There is no input for a customer id, and that is on
purpose: a model can be tricked to ask for the returns of somebody else. The customer always comes from the token.

| | |
|---|---|
| Who can call it | Only `ai-assistant-service`, for a customer. The token must have the audience `commerce-mcp` and the role `CUSTOMER`. The token of the browser does not work here |
| Called from | [McpCommerceClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/McpCommerceClient.java) `getMyReturns` in `ai-assistant-service` |
| Service | `commerce-mcp-server` (8202), no database. It asks `identity-service` and `order-service` |
| Limit | None, it does not go through the gateway |

## Request

A tool is not a REST API. The caller sends a JSON-RPC message with the method `tools/call`. The MCP library writes the
message and the headers for us, and it asks for the list of tools (`tools/list`) first.

| Where | Name | Rule |
|---|---|---|
| Header | `Authorization` | `Bearer eyJ...`, the token from [the token exchange](../identity-service/post-internal-token-exchange.md) |
| Header | `Mcp-Method`, `Mcp-Name` | `tools/call` and `get_my_returns` |
| Header | `MCP-Protocol-Version` | `2026-07-28` |
| Header | `Accept` | `application/json, text/event-stream` |
| Body | `arguments` | Empty. This tool has no input |

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "method": "tools/call",
  "params": {
    "name": "get_my_returns",
    "arguments": {},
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
    A->>R: POST /mcp, tools/call get_my_returns
    alt This caller may not use the tool
        R-->>A: 400, unknown tool
    end
    R->>T: getMyReturns()
    T->>H: findLastReturns(token)
    H->>I: POST /internal/token-exchange
    I-->>H: A new token for this customer, only for order-service
    H->>O: GET /api/orders/returns
    O-->>H: The last 10 returns
    H->>H: Take only the fields we need, without the reason of the customer
    R-->>A: 200 with the returns
```

The two other APIs are [the token exchange](../identity-service/post-internal-token-exchange.md) and
[my last returns](../order-service/get-orders-returns.md).

## Answer

`200 OK`, the newest return first:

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
      "returns": [
        {
          "returnNumber": "R-12",
          "orderNumber": "KD-10007",
          "productName": "Potato Chips",
          "quantity": 1,
          "status": "ACCEPTED",
          "refundAmount": 50.0,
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
| `status` | `REQUESTED`, `ACCEPTED`, `REFUND_PENDING`, `REFUNDED` or `REFUSED` |
| `answer` | Only if our team refused the return: why |
| `courier`, `trackingNumber` | Missing until the customer wrote them |

The list is empty if the customer has no returns.

If a tool fails, the HTTP status is still `200`. The caller must look at `isError`:

| Status | Code | When |
|---|---|---|
| 200 | `isError: true` | "The orders are not available now.": `identity-service` or `order-service` does not answer, or answers with another error |
| 400 | `-32602` | "Unknown tool": there is no such tool, or this caller may not use it |

## After the answer

The server writes a line with `AUDIT` to its log and sends the event `ToolCalled` directly to Kafka, see
[Events](../events.md). The admin sees it in
[the list of tool calls](../ai-governance-service/get-admin-ai-tool-calls.md). The inputs are not in it, only a hash
of them.

## Read the code

1. [CapabilityRepository](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/CapabilityRepository.java) `find`, `callAndLog`
2. [OrderTool](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/api/OrderTool.java) `getMyReturns`
3. [HttpOrderClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpOrderClient.java) `findLastReturns`
4. [TokenExchangeClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/TokenExchangeClient.java) `exchange`
5. [capabilities.yml](../../../services/commerce-mcp-server/src/main/resources/capabilities.yml)
