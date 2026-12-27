package com.shop.notification.api;

import com.shop.notification.application.MessageSaved;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sends new messages to the open pages of the customer at once, with Server-Sent Events (SSE): a normal HTTP answer
 * that stays open. There are three events. "ready": we are connected. "message": a new message. "still-here": nothing
 * new, but the connection works.
 *
 * This is only the fast way. Each message is in the database too, so without a connection nothing is lost.
 */
@Component
public class LiveMessages {

    /** For one customer. Each browser has only one connection, but we notice only after about 40 seconds that one is gone. */
    private static final int MOST_PAGES = 20;

    /** Spring accepts a token for one more minute after its end, because clocks can be a little different. */
    private static final Duration EXTRA_TIME = Duration.ofMinutes(1);

    private record OpenPage(String customerId, SseEmitter connection) {
    }

    private final Set<OpenPage> openPages = ConcurrentHashMap.newKeySet();
    private final Duration stillHereEvery;
    private final int mostConnections;

    public LiveMessages(@Value("${live.still-here-every}") Duration stillHereEvery,
                        @Value("${live.most-connections}") int mostConnections) {
        this.stillHereEvery = stillHereEvery;
        this.mostConnections = mostConnections;
    }

    /**
     * @param loginEndsAt we close the connection when the token is too old. Then the page connects again with a new
     *                    token, and a customer who is blocked gets no new one
     */
    public SseEmitter open(String customerId, Instant loginEndsAt) {
        long pages = openPages.stream().filter(page -> page.customerId().equals(customerId)).count();
        if (pages >= MOST_PAGES || openPages.size() >= mostConnections) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many pages are open.");
        }

        Duration timeLeft = Duration.between(Instant.now(), loginEndsAt.plus(EXTRA_TIME));
        SseEmitter connection = new SseEmitter(Math.max(timeLeft.toMillis(), 1)); // 0 would mean: never close it
        OpenPage page = new OpenPage(customerId, connection);
        connection.onTimeout(connection::complete);
        connection.onCompletion(() -> openPages.remove(page));
        openPages.add(page);

        send(page, "ready", Map.of());
        Thread.startVirtualThread(() -> sayStillHere(page));
        return connection;
    }

    /** After the transaction, because the page loads the order and the messages again when it gets this. */
    @TransactionalEventListener
    public void show(MessageSaved message) {
        LiveMessageResponse response = new LiveMessageResponse(message.title(), message.text(), message.orderId());
        for (OpenPage page : openPages) {
            if (page.customerId().equals(message.customerId())) {
                // Not in this thread: a slow phone must not stop the Kafka listener
                Thread.startVirtualThread(() -> send(page, "message", response));
            }
        }
    }

    /** Only when we write something, we find out that the page is gone. And a proxy closes a silent connection. */
    private void sayStillHere(OpenPage page) {
        try {
            while (openPages.contains(page)) {
                Thread.sleep(stillHereEvery);
                send(page, "still-here", Map.of());
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void send(OpenPage page, String name, Object data) {
        try {
            page.connection().send(SseEmitter.event().name(name).data(data, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException exception) {
            openPages.remove(page); // the customer closed the page. That is normal
        }
    }

    /** Without this, Spring waits 30 seconds for the open connections before it stops. */
    @EventListener(ContextClosedEvent.class)
    public void closeAll() {
        openPages.forEach(page -> page.connection().complete());
    }
}
