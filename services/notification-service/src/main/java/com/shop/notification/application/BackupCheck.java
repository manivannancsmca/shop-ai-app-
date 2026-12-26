package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;

/**
 * Is the newest backup too old? Then the last ones did not work. AlertJob asks every minute.
 * We look only at the files: a broken backup never gets the name "shop-...", see scripts/backup-shop.cmd.
 */
@Component
public class BackupCheck {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.ENGLISH)
            .withZone(ZoneId.systemDefault());

    private final AlertService alertService;
    private final File folder;
    private final Duration tooOld;
    private final Instant startedAt = Instant.now();

    public BackupCheck(AlertService alertService, @Value("${alert.backup-folder}") String folder,
                       @Value("${alert.backup-too-old}") Duration tooOld) {
        this.alertService = alertService;
        this.folder = new File(folder);
        this.tooOld = tooOld;
    }

    public void run() {
        checkAt(Instant.now());
    }

    void checkAt(Instant now) {
        Instant newest = findNewestBackup();
        if (newest == null || newest.plus(tooOld).isAfter(now)) {
            alertService.end(AlertKind.BACKUP_TOO_OLD); // null: you do not use backups
            return;
        }
        // The computer was off at night, so the newest backup is old. The next one needs some time
        if (startedAt.plus(tooOld).isAfter(now)) {
            return;
        }
        alertService.report(AlertKind.BACKUP_TOO_OLD, "The last good backup is from " + TIME.format(newest)
                + ". Please run scripts\\backup-shop.cmd and read what it says.");
    }

    /** Null if there is none. */
    private Instant findNewestBackup() {
        File[] backups = folder.listFiles((dir, name) -> name.startsWith("shop-") && name.endsWith(".tar.gz"));
        if (backups == null) {
            return null; // there is no such folder
        }
        return Arrays.stream(backups)
                .map(file -> Instant.ofEpochMilli(file.lastModified()))
                .max(Instant::compareTo)
                .orElse(null);
    }
}
