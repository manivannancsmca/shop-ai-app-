package com.shop.notification.api;

import com.shop.notification.application.AlertService;
import com.shop.notification.application.BackupCheck;
import com.shop.notification.application.ListOptions;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The problems that AlertJob found, the newest first. */
@RestController
public class AdminAlertController {

    private final AlertService alertService;
    private final BackupCheck backupCheck;

    public AdminAlertController(AlertService alertService, BackupCheck backupCheck) {
        this.alertService = alertService;
        this.backupCheck = backupCheck;
    }

    /** q: words of the title or the text. open=true: only the problems that are still there. */
    @GetMapping("/api/admin/alerts")
    public AlertPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                  @RequestParam(defaultValue = "false") boolean open,
                                  @ParameterObject ListOptions options,
                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return AlertPageResponse.from(alertService.list(q, open, options, page, size));
    }

    /** From when is the newest backup? The page of the alerts shows it. */
    @GetMapping("/api/admin/alerts/backup")
    public BackupResponse getBackup() {
        return new BackupResponse(backupCheck.findNewestBackup());
    }
}
