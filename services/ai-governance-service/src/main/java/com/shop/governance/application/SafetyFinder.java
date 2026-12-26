package com.shop.governance.application;

/**
 * The fast search in the lists of the page "AI safety". It finds the ids of one page, the newest first.
 * Every word must be there, and a part of a word is enough. An empty text finds everything.
 */
public interface SafetyFinder {

    /** guardrail is null for all. */
    Found<String> findBlocks(String text, String guardrail, ListOptions options, int page, int size);

    /** good is null for the answers that nobody checked yet. */
    Found<String> findPickedAnswers(String text, Boolean good, ListOptions options, int page, int size);

    /** result and customerId are null for all. */
    Found<String> findToolCalls(String text, String result, String customerId, ListOptions options, int page, int size);

    /** Call these after the new row is in the database. Without them, the search does not find the row. */
    void addBlock(String id, byte[] searchText);

    void addPickedAnswer(String id, byte[] searchText);

    void addToolCall(String id, byte[] searchText);

    /** After old rows are deleted. A word can be a name, so it must not stay forever. */
    void deleteUnusedWords();
}
