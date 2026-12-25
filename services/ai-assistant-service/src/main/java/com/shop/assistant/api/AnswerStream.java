package com.shop.assistant.api;

import com.shop.assistant.application.AnswerListener;
import com.shop.assistant.application.AnswerStoppedException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Sends an answer in several parts, with Server-Sent Events (SSE). It is one normal HTTP answer that stays open,
 * and each part of it looks like this:
 *
 * event: text
 * data: {"text":"The Whole Wheat Bread fits best."}
 *
 * There are three events. "text": all sentences until now, so the browser replaces the old text.
 * "answer": the end, with the same JSON as the normal answer. "error": something broke after we started.
 */
public class AnswerStream implements AnswerListener {

    private final HttpServletResponse response;
    private final JsonMapper jsonMapper;
    private String sentText = "";

    public AnswerStream(HttpServletResponse response, JsonMapper jsonMapper) {
        this.response = response;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void update(String checkedText) {
        if (checkedText.equals(sentText)) {
            // Nothing new. A line with ":" is a comment, and the browser ignores it.
            // We need it, because only when we write something we find out that the customer has gone
            write(": still working\n\n");
        } else {
            sentText = checkedText;
            sendEvent("text", Map.of("text", checkedText));
        }
    }

    public void sendAnswer(AnswerResponse answer) {
        sendEvent("answer", answer);
    }

    public void sendError(String code, String message) {
        sendEvent("error", Map.of("code", code, "detail", message));
    }

    /** After the first part, the status 200 is on its way. Then we cannot send an error status any more. */
    public boolean hasStarted() {
        return response.isCommitted();
    }

    /** JSON has no real line breaks, so the data is always one line. */
    private void sendEvent(String name, Object data) {
        write("event: " + name + "\ndata: " + jsonMapper.writeValueAsString(data) + "\n\n");
    }

    private void write(String text) {
        try {
            response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
            response.getOutputStream().write(text.getBytes(StandardCharsets.UTF_8));
            response.flushBuffer(); // send it now, do not wait for more
        } catch (IOException exception) {
            throw new AnswerStoppedException(); // the browser closed the connection
        }
    }
}
