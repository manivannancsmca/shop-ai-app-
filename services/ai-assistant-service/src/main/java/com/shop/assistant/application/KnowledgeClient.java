package com.shop.assistant.application;

import com.shop.assistant.domain.Evidence;

import java.util.List;

/** Finds parts of our help documents in rag-service. */
public interface KnowledgeClient {

    /**
     * Best part first. Empty if the documents say nothing about the question.
     * Throws ServiceUnavailableException if we cannot search. This is not the same as an empty list!
     */
    List<Evidence> search(String question);
}
