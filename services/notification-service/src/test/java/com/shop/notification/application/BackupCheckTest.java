package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class BackupCheckTest {

    @TempDir
    Path folder;

    private final AlertService alerts = mock(AlertService.class);
    private final Instant now = Instant.now();
    private final Instant later = now.plus(Duration.ofHours(2));
    private BackupCheck check;

    @BeforeEach
    void setUp() {
        check = new BackupCheck(alerts, folder.toString(), Duration.ofHours(1));
    }

    @Test
    void anOldBackupIsAProblem() throws IOException {
        saveFile("shop-1.tar.gz", now.minus(Duration.ofDays(2)));
        saveFile("shop-2.tar.gz", now);
        // These two are no good backups, so they do not help
        saveFile("new.part", later);
        saveFile("before-restore-3.tar.gz", later);

        check.checkAt(later);

        verify(alerts).report(eq(AlertKind.BACKUP_TOO_OLD), contains("The last good backup is from"));
    }

    @Test
    void aNewBackupEndsTheAlert() throws IOException {
        saveFile("shop-1.tar.gz", later.minus(Duration.ofMinutes(15)));

        check.checkAt(later);

        verify(alerts).end(AlertKind.BACKUP_TOO_OLD);
        verify(alerts, never()).report(any(), any());
    }

    @Test
    void afterTheStartWeWaitForTheNextBackup() throws IOException {
        saveFile("shop-1.tar.gz", now.minus(Duration.ofHours(9))); // the computer was off at night

        check.checkAt(now.plus(Duration.ofMinutes(10)));

        verifyNoInteractions(alerts);
    }

    @Test
    void withoutBackupsThereIsNoAlert() {
        check.checkAt(later);
        new BackupCheck(alerts, folder.resolve("missing").toString(), Duration.ofHours(1)).checkAt(later);

        verify(alerts, never()).report(any(), any());
    }

    private void saveFile(String name, Instant time) throws IOException {
        Path file = Files.createFile(folder.resolve(name));
        Files.setLastModifiedTime(file, FileTime.from(time));
    }
}
