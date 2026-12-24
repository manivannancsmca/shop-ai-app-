package com.shop.assistant.infrastructure;

import com.shop.assistant.application.ServiceUnavailableException;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ToolConfig {

    /**
     * Normally the model gets the error message of a tool, and can try it with other values.
     * But if our shop does not answer, new values do not help. Then we stop and tell the customer.
     */
    @Bean
    public ToolExecutionExceptionProcessor toolExecutionExceptionProcessor() {
        return exception -> {
            if (exception.getCause() instanceof ServiceUnavailableException unavailable) {
                throw unavailable;
            }
            return exception.getMessage();
        };
    }
}
