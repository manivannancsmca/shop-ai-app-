package com.shop.commercemcp.infrastructure;

import com.shop.commercemcp.application.Capability;
import com.shop.commercemcp.application.Capability.Risk;
import com.shop.commercemcp.application.CapabilityProperties;
import io.modelcontextprotocol.modern.McpSchema.Tool;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The checks when the server starts. */
class CapabilityRepositoryTest {

    private final McpSyncTool tool = McpSyncTool.of(
            Tool.builder("find_products", Map.of("type", "object")).build(), (context, request) -> null);

    @Test
    void aToolWithItsCapabilityIsFine() {
        assertDoesNotThrow(() -> create(List.of(tool), capability("find_products", Risk.READ)));
    }

    @Test
    void aToolWithoutACapabilityIsRefused() {
        assertThrows(IllegalStateException.class, () -> create(List.of(tool)));
    }

    @Test
    void aCapabilityWithoutAToolIsRefused() {
        assertThrows(IllegalStateException.class, () -> create(List.of(tool),
                capability("find_products", Risk.READ), capability("get_my_orders", Risk.READ)));
    }

    @Test
    void aToolThatChangesSomethingIsRefused() {
        assertThrows(IllegalStateException.class, () -> create(List.of(tool), capability("find_products", Risk.COMMIT)));
    }

    private CapabilityRepository create(List<McpSyncTool> tools, Capability... capabilities) {
        return new CapabilityRepository(new CapabilityProperties(List.of(capabilities)), tools);
    }

    private Capability capability(String name, Risk risk) {
        return new Capability(name, 1, true, risk, Set.of("CUSTOMER"));
    }
}
