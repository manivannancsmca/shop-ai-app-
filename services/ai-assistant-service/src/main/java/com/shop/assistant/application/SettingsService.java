package com.shop.assistant.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Remembers the settings of the admin, and reads them again every few seconds.
 * So a question does not have to wait for ai-governance-service.
 */
@Service
public class SettingsService {

    private static final Logger log = LoggerFactory.getLogger(SettingsService.class);

    private final SettingsClient settingsClient;

    /** "volatile": the job writes it in one thread, and the questions read it in other threads. */
    private volatile AssistantSettings settings;

    public SettingsService(SettingsClient settingsClient) {
        this.settingsClient = settingsClient;
    }

    @Scheduled(fixedDelayString = "${assistant.read-settings-every}")
    public void readAgain() {
        try {
            settings = settingsClient.getSettings();
        } catch (RuntimeException exception) {
            // We continue with the settings that we have
            log.warn("We cannot read the AI settings: {}", exception.getMessage());
        }
    }

    /** If we never got the settings, we do not answer: maybe the admin switched the assistant off. */
    public AssistantSettings get() {
        AssistantSettings current = settings;
        if (current == null) {
            throw new ServiceUnavailableException(
                    "Ask Kadai is not available now. You can still use the search.", null);
        }
        return current;
    }

    public void checkIsOn() {
        if (!get().assistantOn()) {
            throw new AssistantOffException();
        }
    }
}
