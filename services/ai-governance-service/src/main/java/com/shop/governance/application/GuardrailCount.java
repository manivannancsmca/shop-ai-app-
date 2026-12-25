package com.shop.governance.application;

/** How often a check stopped something. */
public record GuardrailCount(String guardrail, long count) {
}
