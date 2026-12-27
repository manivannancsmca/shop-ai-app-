# See when the newest backup was made

`GET /api/admin/alerts/backup`

Gives the time of the newest backup file of the shop. The page "Alerts" shows it, because without any backup there is
no alert.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [BackupNote.jsx](../../../frontend/src/features/admin/BackupNote.jsx) |
| Service | `notification-service` (8107), only the folder with the backups |
| Limit | 120 calls per minute (route `notifications`) |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminAlertController
    participant K as BackupCheck
    participant F as Folder with the backups
    B->>C: GET /api/admin/alerts/backup
    C->>K: findNewestBackup()
    K->>F: List the files "shop-....tar.gz"
    K-->>C: Time of the newest file, or null
    C-->>B: 200 with the time
```

The folder is the setting `alert.backup-folder`. The script `scripts\backup-shop.cmd` writes the files. A broken backup
never gets a name that starts with `shop-`, so it does not count.

## Answer

`200 OK`. `newestBackup` is `null` if there is no backup or no folder.

```json
{ "newestBackup": "2026-12-27T12:15:00Z" }
```

No special errors.

## Read the code

1. [AdminAlertController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminAlertController.java) `getBackup`
2. [BackupCheck](../../../services/notification-service/src/main/java/com/shop/notification/application/BackupCheck.java) `findNewestBackup`, `run` (the alert when the newest backup is too old)
