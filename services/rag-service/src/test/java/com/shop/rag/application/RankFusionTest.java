package com.shop.rag.application;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankFusionTest {

    @Test
    void whoIsInBothListsWins() {
        assertEquals(List.of("b", "a", "c"), RankFusion.fuse(List.of("a", "b"), List.of("b", "c")));
    }

    @Test
    void oneListCanBeEmpty() {
        assertEquals(List.of("a", "b"), RankFusion.fuse(List.of("a", "b"), List.of()));
    }
}
