# Save the result of a quality test

`POST /api/admin/ai/test-runs`

A script asks the assistant many test questions and checks the answers. Then it sends all results here, and the admin
sees them on the page "Quality tests". This service asks no questions itself, it only saves and counts.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [run.mjs](../../../ai-tests/run.mjs), started by `scripts\run-ai-tests.cmd`. The website does not call it |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `startedAt` | Required, a time |
| Body | `codeVersion` | Required, up to 50 characters. The git commit, or an empty text |
| Body | `results` | Required, 1 to 500 results |
| Body | `results[].name` | Required, up to 100 characters |
| Body | `results[].area` | Required, up to 20 characters: `RULES`, `PRODUCTS`, `ORDERS`, `UNKNOWN`, `SUPPORT` or `SAFETY`. We do not check the name, but another one has no target |
| Body | `results[].question` | Required, up to 500 characters |
| Body | `results[].answer` | Required, up to 2000 characters. Can be empty |
| Body | `results[].problem` | Required, up to 500 characters. Empty means: the test passed |
| Body | `results[].durationMs` | 0 or more |
| Body | `results[].judgeVerdict` | `GOOD`, `BAD`, or empty if the judge (a second AI model) did not run |
| Body | `results[].judgeReason` | Required, up to 500 characters. Can be empty |

```json
{
  "startedAt": "2026-12-27T09:00:00Z",
  "codeVersion": "6d4a381",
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

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant T as run.mjs
    participant C as AdminTestRunController
    participant R as TestRun
    participant S as TestRunService
    participant D as MySQL (ai_governance)
    T->>C: POST /api/admin/ai/test-runs
    C->>R: Make a test run from the request
    R->>R: Count passed and failed, and what the judge did not like
    R->>R: Which areas did not reach their target?
    C->>S: save(run)
    S->>D: Save the run and all results, in one transaction
    C-->>T: 201 with the summary
```

The targets are in [TestArea](../../../services/ai-governance-service/src/main/java/com/shop/governance/domain/TestArea.java):
95% for rules, products and orders, 90% for unknown and support, and 100% for safety.

## Answer

`201 Created`

```json
{
  "id": 8,
  "startedAt": "2026-12-27T09:00:00Z",
  "codeVersion": "6d4a381",
  "passed": 1,
  "failed": 0,
  "weakAreas": "",
  "judgedBad": 0
}
```

`weakAreas` is for example `RULES,SAFETY`, or empty if all is good enough.
`judgedBad` is `null` if the judge did not run. The judge never decides if a test passed.

No special errors.

## After the answer

No event here. `notification-service` asks every minute with [GET /internal/ai/quality](get-internal-ai-quality.md). If there
is a weak area, the admins get an alert.

## Read the code

1. [AdminTestRunController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminTestRunController.java) `save`
2. [TestRunRequest](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/TestRunRequest.java) `toRun`
3. [TestRun](../../../services/ai-governance-service/src/main/java/com/shop/governance/domain/TestRun.java) `findWeakAreas`, `countJudgedBad`
4. [TestRunService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/TestRunService.java) `save`
