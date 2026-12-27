# See one quality test with all questions

`GET /api/admin/ai/test-runs/{id}`

One test run with every question, the answer of the assistant, and the problem if the test failed.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [TestRunPage.jsx](../../../frontend/src/features/admin/safety/TestRunPage.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The number of the test run |

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminTestRunController
    participant S as TestRunService
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/test-runs/8
    C->>S: getRun(id)
    S->>D: Read the run and its results together
    alt Not there
        S-->>B: 404 NOT_FOUND
    end
    C-->>B: 200 with the run and the results
```

## Answer

`200 OK`. The results have the same order as in the test.

```json
{
  "run": {
    "id": 8,
    "startedAt": "2026-12-27T09:00:00Z",
    "codeVersion": "6d4a381",
    "passed": 1,
    "failed": 0,
    "weakAreas": "",
    "judgedBad": 0
  },
  "results": [
    {
      "name": "return-days",
      "area": "RULES",
      "question": "How many days do I have to return a product?",
      "answer": "You can return a product within 10 days after the delivery.",
      "problem": "",
      "durationMs": 4200,
      "judgeVerdict": "GOOD",
      "judgeReason": "The answer has the right number of days."
    }
  ]
}
```

An empty `problem` means that the test passed. `judgeVerdict` is `GOOD`, `BAD` or empty.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no test run with this number |

## Read the code

1. [AdminTestRunController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminTestRunController.java) `get`
2. [TestRunService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/TestRunService.java) `getRun`
3. [TestRunRepository](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/TestRunRepository.java) `findWithResultsById`
