package com.shop.assistant.domain;

/** A part of a published help document that can answer the question. */
public record Evidence(Long documentId, int version, String title, String section, String text) {
}
