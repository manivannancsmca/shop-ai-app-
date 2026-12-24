package com.shop.commercemcp.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties("commerce")
public record CapabilityProperties(List<Capability> capabilities) {
}
