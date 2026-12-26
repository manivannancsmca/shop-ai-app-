package com.shop.governance.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * The fast search in the lists of the page "AI safety". It finds the ids of one page, the newest first.
 * Every word must be there, and a part of a word is enough. An empty text finds everything.
 */
public interface SafetyFinder {

    /** guardrail is null for all. */
    Page<String> findBlocks(String text, String guardrail, Pageable page);

    /** good is null for the answers that nobody checked yet. */
    Page<String> findPickedAnswers(String text, Boolean good, Pageable page);

    /** result and customerId are null for all. */
    Page<String> findToolCalls(String text, String result, String customerId, Pageable page);
}
