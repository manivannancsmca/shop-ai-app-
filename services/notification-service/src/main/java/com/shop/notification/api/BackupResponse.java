package com.shop.notification.api;

import java.time.Instant;

/** newestBackup is null if there is no backup. */
public record BackupResponse(Instant newestBackup) {
}
