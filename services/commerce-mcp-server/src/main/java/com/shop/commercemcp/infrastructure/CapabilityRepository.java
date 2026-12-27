package com.shop.commercemcp.infrastructure;

import com.shop.commercemcp.application.Capability;
import com.shop.commercemcp.application.Capability.Risk;
import com.shop.commercemcp.application.CapabilityProperties;
import com.shop.commercemcp.application.ToolCall;
import com.shop.commercemcp.application.ToolCall.Result;
import com.shop.commercemcp.application.ToolCallPublisher;
import io.modelcontextprotocol.modern.McpSchema.CallToolOutcome;
import io.modelcontextprotocol.modern.McpSchema.CallToolRequest;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import io.modelcontextprotocol.modern.server.feature.McpSyncToolRepository;
import io.modelcontextprotocol.modern.server.feature.ToolsPage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The MCP library asks this class for our tools, for the list and before every call.
 * So this is the one place where we connect the tools with capabilities.yml, check the role and write down who called what.
 */
@Component
public class CapabilityRepository implements McpSyncToolRepository {

    private static final Logger log = LoggerFactory.getLogger(CapabilityRepository.class);

    private final List<Capability> capabilities;
    private final ToolCallPublisher toolCallPublisher;
    private final Map<String, McpSyncTool> tools = new HashMap<>();

    /** modernTools is the list that Spring AI makes from our methods with @McpTool. */
    public CapabilityRepository(CapabilityProperties properties, @Qualifier("modernTools") List<McpSyncTool> tools,
                                ToolCallPublisher toolCallPublisher) {
        this.capabilities = properties.capabilities();
        this.toolCallPublisher = toolCallPublisher;
        tools.forEach(tool -> this.tools.put(tool.definition().name(), tool));

        Set<String> names = new HashSet<>();
        for (Capability capability : capabilities) {
            if (!names.add(capability.name())) {
                throw new IllegalStateException(capability.name() + " is twice in capabilities.yml");
            }
            if (capability.risk() == null || capability.risk() == Risk.COMMIT) {
                throw new IllegalStateException(capability.name() + " needs the risk READ or PREPARE");
            }
        }
        if (!names.equals(this.tools.keySet())) {
            throw new IllegalStateException(
                    "capabilities.yml has " + names + ", but the code has " + this.tools.keySet());
        }
    }

    /** The list for this caller, always in the order of capabilities.yml. */
    @Override
    public ToolsPage list(McpRequestContext context, String cursor) {
        List<McpSyncTool> allowed = new ArrayList<>();
        for (Capability capability : capabilities) {
            if (isAllowed(capability, context)) {
                allowed.add(tools.get(capability.name()));
            }
        }
        return ToolsPage.of(allowed.stream().map(McpSyncTool::definition).toList());
    }

    /** null means "unknown tool". The caller cannot find out that there is a tool for somebody else. */
    @Override
    public McpSyncTool find(McpRequestContext context, String name) {
        for (Capability capability : capabilities) {
            if (capability.name().equals(name) && isAllowed(capability, context)) {
                McpSyncTool tool = tools.get(name);
                return McpSyncTool.of(tool.definition(),
                        (callContext, request) -> callAndLog(capability, tool, callContext, request));
            }
        }
        String customerId = getCustomerId(context);
        log.warn("{} may not call the tool {}", customerId, name);
        toolCallPublisher.publish(new ToolCall(customerId, name, Result.DENIED, Map.of(), Duration.ZERO));
        return null;
    }

    private boolean isAllowed(Capability capability, McpRequestContext context) {
        Jwt login = McpConfig.getLogin(context);
        List<String> roles = login.getClaimAsStringList("roles");
        return capability.enabled() && roles != null && roles.stream().anyMatch(capability.roles()::contains);
    }

    /** A guest has no login, so ai-assistant-service comes with its own token. */
    private String getCustomerId(McpRequestContext context) {
        Jwt login = McpConfig.getLogin(context);
        List<String> roles = login.getClaimAsStringList("roles");
        return roles != null && roles.contains("SERVICE") ? "guest" : login.getSubject();
    }

    /** Who used which tool, and did it work? We do not write down the inputs and results: they can be private. */
    private McpSyncResponse<CallToolOutcome> callAndLog(Capability capability, McpSyncTool tool,
                                                        McpRequestContext context, CallToolRequest request) {
        long start = System.currentTimeMillis();
        Result result = Result.FAILED;
        try {
            McpSyncResponse<CallToolOutcome> response = tool.handler().call(context, request);
            if (response instanceof McpSyncResponse.Result<CallToolOutcome> finished
                    && finished.result() instanceof CallToolResult toolResult
                    && !Boolean.TRUE.equals(toolResult.isError())) {
                result = Result.OK;
            }
            return response;
        } finally {
            String customerId = getCustomerId(context);
            Duration duration = Duration.ofMillis(System.currentTimeMillis() - start);
            log.info("AUDIT customer={} tool={} version={} result={} time={}ms",
                    customerId, capability.name(), capability.version(), result, duration.toMillis());
            toolCallPublisher.publish(
                    new ToolCall(customerId, capability.name(), result, request.arguments(), duration));
        }
    }
}
