package com.shop.assistant.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnswerPreviewTest {

    private String shown;
    private final AnswerPreview preview = new AnswerPreview(text -> shown = text, text -> !text.contains("free"));

    @Test
    void waitsForTheEndOfASentence() {
        preview.modelWrote("We have br");
        assertEquals("", shown);
        preview.modelWrote("We have bread. It is");
        assertEquals("We have bread.", shown);
    }

    @Test
    void aPointInANumberOrAfterRsIsNotTheEnd() {
        preview.modelWrote("It has 4.3 stars and costs Rs. 50 today");
        assertEquals("", shown);
    }

    @Test
    void aBadSentenceIsNeverShown() {
        preview.modelWrote("We have bread. It is free. Take it");
        assertEquals("", shown);
    }

    @Test
    void theGoodSentencesBeforeABadOneStay() {
        preview.modelWrote("We have bread. It");
        preview.modelWrote("We have bread. It is free. Take it");
        assertEquals("We have bread.", shown);
    }
}
