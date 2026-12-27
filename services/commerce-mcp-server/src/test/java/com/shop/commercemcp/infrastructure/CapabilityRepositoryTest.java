package com.shop.commercemcp.infrastructure;

import com.shop.commercemcp.application.Capability;
import com.shop.commercemcp.application.Capability.Risk;
import com.shop.commercemcp.application.CapabilityProperties;
import com.shop.commercemcp.application.ToolCall;
import com.shop.commercemcp.application.ToolCall.Result;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.modern.McpSchema.CallToolRequest;
import io.modelcontextprotocol.modern.McpSchema.Tool;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.oauth2.jwt.Jwt;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The checks when the server starts, and what we write down about each call. */
class CapabilityRepositoryTest {

    private final McpSyncTool tool = McpSyncTool.of(
            Tool.builder("find_products", Map.of("type", "object")).build(), (context, request) -> {
                throw new IllegalStateException("The shop is down");
            });

    private final List<ToolCall> written = new ArrayList<>();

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

    @Test
    void aCallThatFailsIsWrittenDown() {
        CapabilityRepository repository = create(List.of(tool), capability("find_products", Risk.READ));
        McpRequestContext context = login("CUSTOMER");
        CallToolRequest request = CallToolRequest.builder("find_products").arguments(Map.of("text", "milk")).build();

        assertThrows(IllegalStateException.class,
                () -> repository.find(context, "find_products").handler().call(context, request));

        assertEquals(1, written.size());
        assertEquals("customer-1", written.getFirst().customerId());
        assertEquals(Result.FAILED, written.getFirst().result());
        assertEquals(Map.of("text", "milk"), written.getFirst().arguments());
    }

    @Test
    void aCallThatIsNotAllowedIsWrittenDownToo() {
        CapabilityRepository repository = create(List.of(tool), capability("find_products", Risk.READ));

        assertNull(repository.find(login("SERVICE"), "find_products")); // the wrong role
        assertNull(repository.find(login("CUSTOMER"), "delete_all_orders")); // there is no such tool

        assertEquals(List.of(Result.DENIED, Result.DENIED), written.stream().map(ToolCall::result).toList());
    }

    /** ai-assistant-service comes with its own token if a guest asks. */
    @Test
    void aCallForAGuestIsWrittenDownAsGuest() {
        CapabilityRepository repository = create(List.of(tool),
                new Capability("find_products", 1, true, Risk.READ, Set.of("CUSTOMER", "SERVICE")));

        repository.find(login("SERVICE"), "get_my_orders");

        assertEquals("guest", written.getFirst().customerId());
    }

    /** The real capabilities.yml. */
    @Test
    void aGuestSeesOnlyTheToolsAboutProducts() throws IOException {
        PropertySource<?> file = new YamlPropertySourceLoader()
                .load("capabilities", new ClassPathResource("capabilities.yml")).getFirst();
        CapabilityProperties properties = new Binder(ConfigurationPropertySources.from(file))
                .bind("commerce", CapabilityProperties.class).get();

        assertEquals(List.of("find_products", "find_matching_products", "get_product_reviews"),
                properties.capabilities().stream().filter(capability -> capability.roles().contains("SERVICE"))
                        .map(Capability::name).toList());
    }

    private McpRequestContext login(String role) {
        Jwt token = Jwt.withTokenValue("token").header("alg", "none")
                .subject("customer-1").claim("roles", List.of(role)).build();
        McpRequestContext context = mock(McpRequestContext.class);
        when(context.transportContext()).thenReturn(McpTransportContext.create(Map.of("login", token)));
        return context;
    }

    private CapabilityRepository create(List<McpSyncTool> tools, Capability... capabilities) {
        return new CapabilityRepository(new CapabilityProperties(List.of(capabilities)), tools, written::add);
    }

    private Capability capability(String name, Risk risk) {
        return new Capability(name, 1, true, risk, Set.of("CUSTOMER"));
    }
}
