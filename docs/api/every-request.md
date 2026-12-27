# What happens with every request

The pages in this folder show the work of one API. The steps here are the same for all of them, so the other pages
do not repeat them.

## A request from the browser

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant G as api-gateway (8088)
    participant R as Redis
    participant S as The service
    B->>G: Request, with "Authorization: Bearer (token)" after the login
    G->>G: Check the token and the role
    alt The token is broken or too old, or there is no token but this address needs one
        G-->>B: 401
    else The address is /api/admin/... but the person is not an admin
        G-->>B: 403
    end
    opt An address of the route "login": everything with a password
        G->>R: Do you answer?
        Note over G,R: Without Redis nobody counts wrong passwords, so the answer is 503
    end
    G->>R: Take coins for this customer or this IP address
    alt No coins left
        G-->>B: 429
    end
    G->>S: The same request
    S->>S: Check the token and the role again
    S->>S: Check the fields of the request
    alt A field is not valid
        S-->>B: 400
    end
    S->>S: Do the work (see the page of the API)
    S-->>G: Answer
    G-->>B: The same answer
```

- **Open addresses.** Products, the search, the cart, Ask Kadai, login and some more need no token. But if the browser sends a
  broken or old token there, the answer is still `401`.
- **The addresses under `/api/auth/`.** The gateway lets all of them through. `identity-service` checks who may call
  the account pages.
- **The limit.** It works like a bucket of coins, and coins come back every second. "120 per minute" means: 120 calls
  at once are possible, then 2 more per second. If Redis is down, there is no limit, but everything with a
  password is closed: login, register, forgot, reset or change the password, change the email, delete the account.

| What | Where |
|---|---|
| Which address goes to which service, and how many calls are allowed | [application.yml](../../services/api-gateway/src/main/resources/application.yml) of `api-gateway` |
| Who may call what, first check | [SecurityConfig](../../services/api-gateway/src/main/java/com/shop/gateway/SecurityConfig.java) of `api-gateway` |
| Who may call what, second check | `SecurityConfig` of each service. Only `product-query-service` has none, because everybody may read products |
| No login and no other call with a password without Redis | [LoginNeedsRedisFilter](../../services/api-gateway/src/main/java/com/shop/gateway/LoginNeedsRedisFilter.java) |
| The internet address of a guest for Ask Kadai | [GuestAddressFilter](../../services/api-gateway/src/main/java/com/shop/gateway/GuestAddressFilter.java) |
| Errors as JSON | `ApiExceptionHandler` of each service |
| The browser gets a new token after a `401` and tries again | [httpClient.js](../../frontend/src/shared/httpClient.js) |

The gateway waits 12 seconds for a service. For questions of customers to the AI it waits 120 seconds. The live messages have no
limit, because that connection stays open.

## A request from one service to another

Most of these addresses start with `/internal/`. They have no route in the gateway, so a browser cannot reach them.

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as Service A
    participant I as identity-service (9000)
    participant S as Service B
    A->>I: POST /internal/service-token (name and secret of service A)
    I-->>A: Token with the role SERVICE
    Note over A: A uses the token again until 1 minute before its end
    A->>S: GET /internal/... with this token
    S->>S: Check the token and the role SERVICE
    S-->>A: Answer
```

If a service calls another one for a customer, for example the AI chat that looks up an order, it does not use this
token. It changes the token of the customer into one that works only for the next service, see
[POST /internal/token-exchange](identity-service/post-internal-token-exchange.md).

Some services also call open addresses of another service directly and without a token, for example
`product-query-service` calls `/api/published-products`. The page of each API says who calls it.

## Money and time in the answers

- **Money** is in rupees. The database keeps 4 decimals, so a real answer often shows `250.0000`. Many examples here say
  `250.00`. The value is the same.
- **Time** is in UTC, for example `2026-12-27T12:30:00Z`. The website shows the time of the computer of the user.

## What an error looks like

**From a service.** All services use the same format ("Problem Details"). `code` is for programs, `detail` is for
people.

```json
{
  "detail": "This offer has expired. Please check the price again.",
  "status": 409,
  "title": "Conflict",
  "code": "QUOTE_EXPIRED"
}
```

With `VALIDATION_FAILED` there is also `errors`, with one text for each wrong field:

```json
{
  "detail": "Some fields are not valid.",
  "status": 400,
  "title": "Bad Request",
  "code": "VALIDATION_FAILED",
  "errors": { "quantity": "must be greater than or equal to 1" }
}
```

**From the gateway.** A `401` has no body. A `500`, `503` or `504` has another format, without `code` and `detail`:

```json
{
  "timestamp": "2026-12-27T12:55:33.725Z",
  "path": "/api/products/1",
  "status": 504,
  "error": "Gateway Timeout",
  "requestId": "4617c37c-4"
}
```

These errors are possible for every API. The other pages list only the errors that are special for one API.

| Status | Code | From | When |
|---|---|---|---|
| 400 | `VALIDATION_FAILED` | Service | A field in the body is missing or not valid |
| 400 | none | Service | The JSON or a number cannot be read, a needed parameter is missing, or `sort` has an unknown name |
| 400 | see right | Service | A rule for a parameter in the address (`page`, `size`, `q`) is broken. `order-service`, `notification-service` and `ai-governance-service` send `VALIDATION_FAILED`, the others send no code |
| 401 | none | Both | No token, or the token is broken or too old |
| 403 | none | Both | The token is fine, but this person may not do this |
| 429 | none | Gateway | Too many calls |
| 500 | `INTERNAL_ERROR` | Service | A mistake in our code. The details are only in the log |
| 500 | none | Gateway | The service is not running |
| 503 | none | Gateway | An address of the route `login` without Redis: everything with a password |
| 504 | none | Gateway | The service was too slow |
