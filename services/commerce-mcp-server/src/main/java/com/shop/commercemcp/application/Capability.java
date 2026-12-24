package com.shop.commercemcp.application;

import java.util.Set;

/** One entry of capabilities.yml. */
public record Capability(String name, int version, boolean enabled, Risk risk, Set<String> roles) {

    public enum Risk {
        READ, PREPARE, COMMIT
    }
}
