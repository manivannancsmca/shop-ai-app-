package com.shop.notification.application;

import com.shop.notification.domain.AlertKind;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Does a Kafka message wait too long? We do not count the messages, because 1000 messages are no
 * problem if the service handles them in a minute, but one message that nobody handles is a problem.
 */
@Component
public class WaitingMessagesCheck {

    /** At the time "since", there were messages up to the number "end". The service must reach it in time. */
    private record Goal(long end, Instant since) {
    }

    private final WaitingMessagesClient waitingMessagesClient;
    private final AlertService alertService;
    private final Duration waitLimit;
    private final Map<String, Goal> goals = new HashMap<>();

    public WaitingMessagesCheck(WaitingMessagesClient waitingMessagesClient, AlertService alertService,
                                @Value("${alert.messages-wait}") Duration waitLimit) {
        this.waitingMessagesClient = waitingMessagesClient;
        this.alertService = alertService;
        this.waitLimit = waitLimit;
    }

    public void run() {
        boolean someWait = false;
        Set<String> tooSlow = new TreeSet<>(); // sorted by name
        for (WaitingMessages messages : waitingMessagesClient.readAll()) {
            String key = messages.service() + " " + messages.topicPart();
            if (messages.handled() >= messages.end()) {
                goals.remove(key);
                continue;
            }
            someWait = true;
            Goal goal = goals.get(key);
            if (goal == null || messages.handled() >= goal.end()) {
                goals.put(key, new Goal(messages.end(), Instant.now())); // the next goal
            } else if (!goal.since().plus(waitLimit).isAfter(Instant.now())) {
                tooSlow.add(messages.service());
            }
        }

        if (!tooSlow.isEmpty()) {
            alertService.report(AlertKind.WAITING_MESSAGES, "These applications do not handle their messages: "
                    + String.join(", ", tooSlow) + ". Please check if they are running, and look at their logs.");
        } else if (!someWait) {
            alertService.end(AlertKind.WAITING_MESSAGES);
        }
    }
}
