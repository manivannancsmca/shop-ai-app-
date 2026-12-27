# List the last quality tests

`GET /api/admin/ai/test-runs`

The newest 20 test runs of the assistant, without the questions. For those, open
[one run](get-admin-ai-test-runs-id.md).

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [TestRunsPage.jsx](../../../frontend/src/features/admin/safety/TestRunsPage.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

Nothing. There are no pages, always the newest 20.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminTestRunController
    participant S as TestRunService
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/test-runs
    C->>S: listNewest()
    S->>D: Read the 20 runs with the highest ids
    C-->>B: 200 with the list
```

## Answer

`200 OK`, the newest first:

```json
[
  {
    "id": 8,
    "startedAt": "2026-12-27T09:00:00Z",
    "codeVersion": "6d4a381",
    "passed": 40,
    "failed": 2,
    "weakAreas": "RULES",
    "judgedBad": 3
  }
]
```

`weakAreas` is empty if all areas reached their target, and `null` for a very old run. `judgedBad` is `null` if the
judge did not run.

No special errors.

## Read the code

1. [AdminTestRunController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminTestRunController.java) `list`
2. [TestRunService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/TestRunService.java) `listNewest`
3. [TestRunSummary](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/TestRunSummary.java) `from`
