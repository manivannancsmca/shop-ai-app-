package com.shop.assistant.application;

/** Asks ai-governance-service for the settings. */
public interface SettingsClient {

    AssistantSettings getSettings();
}
