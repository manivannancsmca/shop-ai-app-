# Get our public keys

`GET /.well-known/jwks.json`

Every service checks the signature of a token by itself. For this it needs the public keys, and it reads them here.
With a public key you can check a token, but you cannot make one. So everybody may see them.

| | |
|---|---|
| Who can call it | Everybody who can reach port 9000. The gateway has no route for it |
| Called from | Spring Security in every service with a login check, also in `api-gateway` and in `identity-service` itself. The address is in `jwk-set-uri`, for example in [application.yml](../../../services/order-service/src/main/resources/application.yml) of `order-service` |
| Service | `identity-service` (9000), from its memory |
| Limit | None, it does not go through the gateway |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant S as Any service
    participant C as JwksController
    participant K as TokenKeys
    Note over S: A token arrives, and its key is not known yet
    S->>C: GET /.well-known/jwks.json
    C->>K: all()
    K-->>C: Key pairs, the newest one first
    C->>C: Remove the private parts
    C-->>S: 200 with the public keys
    S->>S: Check the signature, and remember the keys
```

## Answer

`200 OK` (the key `n` is much longer in reality):

```json
{
  "keys": [
    { "kty": "RSA", "e": "AQAB", "kid": "5b0c1f0e-6a55-4c1b-9d0e-2f6f2a1f7c11", "iat": 1798374600, "n": "naNf6XI3..." }
  ]
}
```

`kid` is the name of the key. Every token has the same name in its header, so a service knows which key to use.
`iat` is the time when we made the key, in seconds. After a [change of the key](post-admin-token-keys.md), there are
two keys for some time.

No special errors.

## Read the code

1. [JwksController](../../../services/identity-service/src/main/java/com/shop/identity/api/JwksController.java) `publicKeys`
2. [TokenKeys](../../../services/identity-service/src/main/java/com/shop/identity/application/TokenKeys.java) `all`
