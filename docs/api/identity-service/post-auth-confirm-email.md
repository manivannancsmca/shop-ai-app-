# Use the link for a new email address

`POST /api/auth/confirm-email`

The customer opened the link from [POST /api/auth/change-email](post-auth-change-email.md). Now the account gets the
new address. The customer must be logged in here too: with a typing mistake in the address, a stranger gets the link.

| | |
|---|---|
| Who can call it | A customer. The gateway lets all calls to `/api/auth/` through, so `identity-service` checks the role |
| Called from | [ConfirmEmailPage.jsx](../../../frontend/src/features/account/ConfirmEmailPage.jsx) |
| Service | `identity-service` (9000), MySQL |
| Limit | 120 calls per minute (route `identity`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `token` | Required, up to 200 characters. The last part of the link, after `token=` |

```json
{ "token": "the-text-from-the-link" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as EmailChangeController
    participant S as EmailChangeService
    participant D as MySQL (identity)
    B->>C: POST /api/auth/confirm-email
    C->>S: confirm(customer, token)
    S->>D: Read the customer
    alt Deleted or blocked
        S-->>B: 404 NOT_FOUND or 403 ACCOUNT_BLOCKED
    end
    S->>D: Find the hash of the token and lock the row
    alt Not found, older than 30 minutes, or the link of another account
        S-->>B: 409 EMAIL_LINK_NOT_VALID
    end
    S->>D: Did somebody register with this address since then?
    alt Yes
        S-->>B: 409 EMAIL_ALREADY_USED
    end
    S->>D: Save the new email and the event CustomerChanged, delete the email change and password reset links
    S-->>C: Customer
    C-->>B: 200 with the new email
```

The links for a new password must go too, because they are in the old mailbox. The customer stays logged in.

## Answer

`200 OK`:

```json
{ "email": "new.address@example.com", "fullName": "Test Customer" }
```

| Status | Code | When |
|---|---|---|
| 403 | `ACCOUNT_BLOCKED` | An admin blocked the customer |
| 404 | `NOT_FOUND` | The account does not exist any more |
| 409 | `EMAIL_LINK_NOT_VALID` | The link is too old, was used, or belongs to another account. The answer does not say which one |
| 409 | `EMAIL_ALREADY_USED` | Somebody registered with this address after we sent the link |
| 409 | `DATA_CONFLICT` | Somebody took this address at the same moment |
| 409 | `STALE_VERSION` | Somebody changed this customer at the same moment |

## After the answer

The event `CustomerChanged` has only the customer id. `payment-service` asks for the new email with
[POST /internal/users/list](post-internal-users-list.md) and updates its search. See [Events](../events.md).

## Read the code

1. [EmailChangeController](../../../services/identity-service/src/main/java/com/shop/identity/api/EmailChangeController.java) `confirmEmail`
2. [EmailChangeService](../../../services/identity-service/src/main/java/com/shop/identity/application/EmailChangeService.java) `confirm`, `checkIsFree`
3. [EmailChangeTokenRepository](../../../services/identity-service/src/main/java/com/shop/identity/application/EmailChangeTokenRepository.java) `findAndLock`, `deleteByUser`
4. [CustomerEventService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerEventService.java) `customerChanged`
