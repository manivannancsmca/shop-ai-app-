package com.shop.commercemcp.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

/**
 * The inputs of a tool can be private, so we do not save them. From a hash nobody can read them,
 * but the same inputs always give the same hash. So we see if an AI asks the same thing again and again.
 */
public final class ArgumentHash {

    private ArgumentHash() {
    }

    public static String of(Map<String, Object> arguments) {
        try {
            String sorted = new TreeMap<>(arguments).toString(); // the order of the inputs must not matter
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(sorted.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception); // every Java has SHA-256
        }
    }
}
