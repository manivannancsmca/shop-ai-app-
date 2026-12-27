# Change a customer token into one for another service

`POST /internal/token-exchange`

Ask Kadai calls other services for a customer. It does not send the token of the browser there, because with that token
you can do everything that the customer can do. The new token works for only one audience and for a short time.

| | |
|---|---|
| Who can call it | A service with its name and secret, and only if there is a rule for it. No token in the header is needed |
| Called from | `TokenExchangeClient` of [ai-assistant-service](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/TokenExchangeClient.java) and [commerce-mcp-server](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/TokenExchangeClient.java) |
| Service | `identity-service` (9000), no database |
| Limit | None, it does not go through the gateway |

The rules are in [application.yml](../../../services/identity-service/src/main/resources/application.yml). A service
cannot choose the new audience:

| Service | The old token must be for | The new token is for |
|---|---|---|
| `ai-assistant-service` | `shop` | `commerce-mcp` |
| `commerce-mcp-server` | `commerce-mcp` | `order-service` |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `serviceName` | Required. The name of the service that asks |
| Body | `secret` | Required. The secret of this service |
| Body | `customerToken` | Required. The token that the service received from its caller |

```json
{ "serviceName": "ai-assistant-service", "secret": "the-secret-from-the-env-file", "customerToken": "eyJ..." }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as Service, for example ai-assistant-service
    participant C as ServiceTokenController
    participant S as TokenExchangeService
    participant T as TokenService
    A->>C: POST /internal/token-exchange
    C->>C: Compare the secret with the one in the settings
    alt Unknown name or wrong secret
        C-->>A: 401 LOGIN_FAILED
    end
    C->>S: exchange(name, customerToken)
    alt No rule for this service
        S-->>A: 401 LOGIN_FAILED
    end
    S->>S: Check the signature, the issuer, the time and the audience of the old token
    alt Something is wrong
        S-->>A: 401 LOGIN_FAILED
    end
    S->>T: createExchangedToken(old token, new audience)
    T-->>S: Token for the same person with the same roles
    C-->>A: 200 with the new token
```

## Answer

`200 OK`:

```json
{ "accessToken": "eyJ...", "expiresInSeconds": 120 }
```

The new token is valid for 2 minutes, but never longer than the old one. `expiresInSeconds` is always 120, also when the
token ends earlier. Our two callers do not use this field, they ask for a new token when they need one.

| Status | Code | When |
|---|---|---|
| 401 | `LOGIN_FAILED` | The secret is wrong, there is no rule for the service, or the old token is not valid, too old or for another audience |

An old token is refused at once when its time is over. The other checks in our services allow one more minute.

## Read the code

1. [ServiceTokenController](../../../services/identity-service/src/main/java/com/shop/identity/api/ServiceTokenController.java) `exchange`, `checkSecret`
2. [TokenExchangeService](../../../services/identity-service/src/main/java/com/shop/identity/application/TokenExchangeService.java) `exchange`, `read`
3. [TokenService](../../../services/identity-service/src/main/java/com/shop/identity/application/TokenService.java) `createExchangedToken`
4. [TokenExchangeClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/TokenExchangeClient.java) `exchange` in `ai-assistant-service`
