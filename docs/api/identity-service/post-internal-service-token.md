# Get a token for a service

`POST /internal/service-token`

The login for our own services. A service sends its name and its secret, and gets a token with the role SERVICE. With
this token it can call the `/internal/` addresses of the other services.

| | |
|---|---|
| Who can call it | Every caller with the name and the secret of a service. No token is needed |
| Called from | `ServiceTokenClient` of [order-service](../../../services/order-service/src/main/java/com/shop/order/infrastructure/ServiceTokenClient.java), [notification-service](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/ServiceTokenClient.java), [payment-service](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/ServiceTokenClient.java) and [ai-assistant-service](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/ServiceTokenClient.java) |
| Service | `identity-service` (9000), no database. The secrets come from `infra\.env` |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `serviceName` | Required. One of the names under `service-secrets` in [application.yml](../../../services/identity-service/src/main/resources/application.yml) |
| Body | `secret` | Required. The secret of this service |

```json
{ "serviceName": "order-service", "secret": "the-secret-from-the-env-file" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant S as Service, for example order-service
    participant C as ServiceTokenController
    participant T as TokenService
    S->>C: POST /internal/service-token
    C->>C: Compare the secret with the one in the settings
    alt Unknown name or wrong secret
        C-->>S: 401 LOGIN_FAILED
    end
    C->>T: createServiceToken(name)
    T-->>C: Token with the role SERVICE, for the audience shop
    C-->>S: 200 with the token
    S->>S: Use the token again until 1 minute before its end
```

`identity-service` also calls other services. It makes its own token directly with `TokenService`, without this call.

## Answer

`200 OK`. The token is valid for 15 minutes. There is no cookie and no refresh token, the service just asks again:

```json
{ "accessToken": "eyJ...", "expiresInSeconds": 900 }
```

| Status | Code | When |
|---|---|---|
| 401 | `LOGIN_FAILED` | The name is unknown or the secret is wrong. The answer is the same for both |

## Read the code

1. [ServiceTokenController](../../../services/identity-service/src/main/java/com/shop/identity/api/ServiceTokenController.java) `create`, `checkSecret`, `isEqual`
2. [TokenService](../../../services/identity-service/src/main/java/com/shop/identity/application/TokenService.java) `createServiceToken`
3. [ServiceTokenClient](../../../services/order-service/src/main/java/com/shop/order/infrastructure/ServiceTokenClient.java) `getToken` in `order-service`
