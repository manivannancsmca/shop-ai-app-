package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Are all our applications running? AlertJob asks every minute. */
@Component
public class ApplicationCheck {

    private final StatusClient statusClient;
    private final AlertService alertService;
    private final ApplicationList applications;
    private final Duration downLimit;

    // Only one thread uses these two, so a normal map and a normal set are enough
    private final Map<String, Instant> downSince = new HashMap<>();
    private final Set<String> reported = new HashSet<>();

    public ApplicationCheck(StatusClient statusClient, AlertService alertService, ApplicationList applications,
                            @Value("${alert.application-down}") Duration downLimit) {
        this.statusClient = statusClient;
        this.alertService = alertService;
        this.applications = applications;
        this.downLimit = downLimit;
    }

    public void run() {
        check(applications.shop(), AlertKind.APPLICATION_DOWN);
        check(applications.ai(), AlertKind.AI_APPLICATION_DOWN);
    }

    private void check(Map<String, String> group, AlertKind kind) {
        Set<String> down = new TreeSet<>(); // sorted by name
        Set<String> downTooLong = new TreeSet<>();
        group.forEach((name, url) -> {
            if (statusClient.isRunning(url)) {
                downSince.remove(name);
                reported.remove(name);
                return;
            }
            down.add(name);
            Instant since = downSince.computeIfAbsent(name, key -> Instant.now());
            if (!since.plus(downLimit).isAfter(Instant.now())) {
                downTooLong.add(name);
            }
        });

        if (down.isEmpty()) {
            alertService.end(kind);
        } else if (!downTooLong.isEmpty()) {
            if (!reported.containsAll(downTooLong)) {
                // One more application stopped. A new alert sends a new email, a changed text does not
                alertService.end(kind);
            }
            alertService.report(kind, "Not running: " + String.join(", ", downTooLong)
                    + ". Please look at the window of the application, and start it again.");
            reported.addAll(downTooLong);
        }
    }
}
