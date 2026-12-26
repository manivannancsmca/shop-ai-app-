package com.shop.identity.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

/** The "identity" settings from application.yml. */
@ConfigurationProperties("identity")
public record IdentityProperties(
        String issuer,
        Duration accessTokenValidFor,
        Duration exchangedTokenValidFor,
        Duration refreshTokenValidFor,
        Duration refreshTokenGraceTime,
        Duration passwordResetValidFor,
        String passwordResetPage,
        Duration emailChangeValidFor,
        String emailChangePage,
        String keyFile,
        Duration newKeyAfter,
        String adminEmail,
        String adminPassword,
        Map<String, String> serviceSecrets,
        Map<String, ExchangeRule> tokenExchange) {

    /** A token for the audience "from" can become a token for the audience "to". */
    public record ExchangeRule(String from, String to) {
    }
}
