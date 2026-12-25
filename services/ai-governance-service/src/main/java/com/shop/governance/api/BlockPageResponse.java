package com.shop.governance.api;

import com.shop.governance.domain.GuardrailBlock;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

public record BlockPageResponse(List<BlockResponse> blocks, int page, int size, long total) {

    public record BlockResponse(String id, Instant occurredAt, String guardrail, String question,
                                String blockedAnswer) {
    }

    public static BlockPageResponse from(Page<GuardrailBlock> result) {
        List<BlockResponse> blocks = result.getContent().stream()
                .map(block -> new BlockResponse(block.getEventId(), block.getOccurredAt(), block.getGuardrail(),
                        block.getQuestion(), block.getBlockedAnswer()))
                .toList();
        return new BlockPageResponse(blocks, result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
