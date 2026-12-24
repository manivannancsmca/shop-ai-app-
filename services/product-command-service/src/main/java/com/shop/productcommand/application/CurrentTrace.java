package com.shop.productcommand.application;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;

/**
 * A trace is the path of one request through all services. Between HTTP calls, the OpenTelemetry agent passes
 * its id on. But our events wait in MySQL, where the agent cannot help. So we save the id with the event.
 */
public class CurrentTrace {

    private CurrentTrace() {
    }

    /** In the format of the standard header "traceparent": version-trace-span-flags. Null if the monitoring is off. */
    public static String get() {
        SpanContext span = Span.current().getSpanContext();
        if (!span.isValid()) {
            return null;
        }
        return "00-" + span.getTraceId() + "-" + span.getSpanId() + "-" + span.getTraceFlags().asHex();
    }
}
