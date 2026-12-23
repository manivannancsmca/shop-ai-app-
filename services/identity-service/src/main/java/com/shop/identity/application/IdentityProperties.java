package com.shop.identity.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

/** The "identity" settings from application.yml. */
@ConfigurationProperties("identity")
public record IdentityProperties(
        String issuer,
        Duration accessTokenValidFor,
        Duration refreshTokenValidFor,
        Duration passwordResetValidFor,
        String passwordResetPage,
        String keyFile,
        String adminEmail,
        String adminPassword,
        Map<String, String> serviceSecrets) {
}
