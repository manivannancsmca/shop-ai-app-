package com.shop.assistant.application;

/** Somebody who wants to see the answer while the model is still writing it. */
public interface AnswerListener {

    /**
     * We call this for every piece that the model writes.
     * checkedText is the part of the answer that passed our checks, so it is often the same as before.
     * Throws AnswerStoppedException if the customer does not wait any more.
     */
    void update(String checkedText);
}
