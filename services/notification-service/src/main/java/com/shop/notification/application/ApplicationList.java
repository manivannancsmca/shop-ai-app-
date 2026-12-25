package com.shop.notification.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/** Name and address of our applications, from application.yml. "ai" are the ones that only Ask Kadai needs. */
@ConfigurationProperties("applications")
public record ApplicationList(Map<String, String> shop, Map<String, String> ai) {

    public ApplicationList {
        // If somebody removes all lines of a group, Spring gives us null
        shop = shop == null ? Map.of() : shop;
        ai = ai == null ? Map.of() : ai;
    }
}
