# List what the AI did in our shop

`GET /api/admin/ai/tool-calls`

Every call of a tool of `commerce-mcp-server`: for which customer, which tool, and did it work? The inputs are not
saved, because they can be private. Nobody can change or delete a row with an API.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [ToolCallsPage.jsx](../../../frontend/src/features/admin/safety/ToolCallsPage.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `q` | A part of the tool, the customer id or the trace id, up to 200 characters. Without it: all |
| Address | `result` | `OK`, `FAILED` or `DENIED`. Without it: all. An unknown value gives an empty list |
| Address | `customerId` | Only the calls for this customer. Without it: all |
| Address | `from`, `to` | The first and the last day, for example `2026-12-01`. Both can be missing |
| Address | `sort` | Only `occurredAt`. Everything else is a `400` |
| Address | `desc` | With `sort`: `true` is the newest first, `false` or missing is the oldest first |
| Address | `page` | From 0. Without it: 0 |
| Address | `size` | 1 to 100. Without it: 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminToolCallController
    participant S as ToolCallService
    participant W as WordIndex
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/tool-calls?result=FAILED
    C->>S: list(text, result, customerId, options, page, size)
    S->>W: Find the ids of this page (MySqlSafetyFinder)
    W->>D: Search the words, then the rows with all of them
    S->>D: Read the rows with these ids
    C-->>B: 200 with the page
```

## Answer

`200 OK`, without `sort` the newest first:

```json
{
  "calls": [
    {
      "id": "5e6a1c1b-6f0e-4a7e-a1f5-0c4d8a2b9e77",
      "occurredAt": "2026-12-27T09:15:00Z",
      "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "tool": "find_products",
      "result": "OK",
      "argumentHash": "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
      "durationMs": 85,
      "traceId": ""
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "hasMore": false
}
```

| Field | Meaning |
|---|---|
| `result` | `DENIED`: the caller may not use this tool, or there is no such tool |
| `argumentHash` | The same inputs always have the same hash. So we see if an AI asks the same thing again and again. Empty for `DENIED` |
| `traceId` | To find the call in Grafana. Empty if the monitoring was off |
| `total`, `hasMore` | With `q`, we count only to 1000. `hasMore` is `true` if there are more |

The rows come from the event `ToolCalled`, see [Events](../events.md). A job deletes them after one year.

No special errors.

## Read the code

1. [AdminToolCallController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminToolCallController.java) `list`
2. [ToolCallService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/ToolCallService.java) `list`
3. [MySqlSafetyFinder](../../../services/ai-governance-service/src/main/java/com/shop/governance/infrastructure/MySqlSafetyFinder.java) `findToolCalls`
4. [WordIndex](../../../services/ai-governance-service/src/main/java/com/shop/governance/infrastructure/WordIndex.java) `find`
