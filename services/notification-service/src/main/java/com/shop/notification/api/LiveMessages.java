package com.shop.notification.api;

import com.shop.notification.application.MessageSaved;
import com.shop.notification.application.OrderChanged;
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
 * that stays open. There are four events. "ready": we are connected. "message": a new message for this customer.
 * "order": an order changed, only for admins. "still-here": nothing new, but the connection works.
 *
 * This is only the fast way. Everything is in the database too, so without a connection nothing is lost.
 */
@Component
public class LiveMessages {

    /** For one customer or admin. Each browser has only one connection, but we notice only after about 40 seconds that one is gone. */
    private static final int MOST_PAGES = 20;

    /** Spring accepts a token for one more minute after its end, because clocks can be a little different. */
    private static final Duration EXTRA_TIME = Duration.ofMinutes(1);

    private record OpenPage(String userId, boolean isAdmin, SseEmitter connection) {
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
        return open(customerId, false, loginEndsAt);
    }

    /** @param loginEndsAt see above */
    public SseEmitter openForAdmin(String adminId, Instant loginEndsAt) {
        return open(adminId, true, loginEndsAt);
    }

    private SseEmitter open(String userId, boolean isAdmin, Instant loginEndsAt) {
        long pages = openPages.stream().filter(page -> page.userId().equals(userId)).count();
        if (pages >= MOST_PAGES || openPages.size() >= mostConnections) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many pages are open.");
        }

        Duration timeLeft = Duration.between(Instant.now(), loginEndsAt.plus(EXTRA_TIME));
        SseEmitter connection = new SseEmitter(Math.max(timeLeft.toMillis(), 1)); // 0 would mean: never close it
        OpenPage page = new OpenPage(userId, isAdmin, connection);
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
            if (!page.isAdmin() && page.userId().equals(message.customerId())) {
                sendLater(page, "message", response);
            }
        }
    }

    /** All admins see all orders. They get only the id, and the page loads the order itself. */
    @EventListener
    public void show(OrderChanged change) {
        for (OpenPage page : openPages) {
            if (page.isAdmin()) {
                sendLater(page, "order", change);
            }
        }
    }

    /** In its own thread: a slow phone must not stop the Kafka listener. */
    private void sendLater(OpenPage page, String name, Object data) {
        Thread.startVirtualThread(() -> send(page, name, data));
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
            openPages.remove(page); // the page was closed. That is normal
        }
    }

    /** Without this, Spring waits 30 seconds for the open connections before it stops. */
    @EventListener(ContextClosedEvent.class)
    public void closeAll() {
        openPages.forEach(page -> page.connection().complete());
    }
}
