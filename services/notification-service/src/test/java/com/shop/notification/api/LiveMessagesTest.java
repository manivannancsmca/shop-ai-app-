package com.shop.notification.api;

import com.shop.notification.application.MessageSaved;
import com.shop.notification.application.OrderChanged;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class LiveMessagesTest {

    private static final MessageSaved PACKED =
            new MessageSaved("customer-1", 10001L, "Your order KD-10001 is packed", "We send it soon.");

    private final LiveMessages liveMessages = new LiveMessages(Duration.ofMillis(100), 22);
    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new TestController(liveMessages)).build();

    @Test
    void onlyThePagesOfThisCustomerGetTheMessage() throws Exception {
        MockHttpServletResponse own = openPage("customer-1");
        MockHttpServletResponse ownOnThePhone = openPage("customer-1");
        MockHttpServletResponse other = openPage("customer-2");

        liveMessages.show(PACKED);

        String expected = "event:message\ndata: {\"title\":\"Your order KD-10001 is packed\","
                + "\"text\":\"We send it soon.\",\"orderId\":10001}\n\n";
        waitFor(own, expected);
        waitFor(ownOnThePhone, expected);
        assertTrue(other.getContentAsString().startsWith("event:ready\ndata: {}\n\n"));
        assertFalse(other.getContentAsString().contains("KD-10001"));
    }

    @Test
    void allAdminsHearAboutEachOrderButNoCustomerDoes() throws Exception {
        MockHttpServletResponse admin = openPage("/admin-stream", "admin-1");
        MockHttpServletResponse otherAdmin = openPage("/admin-stream", "admin-2");
        MockHttpServletResponse customer = openPage("customer-1");

        liveMessages.show(new OrderChanged(10001L));
        liveMessages.show(PACKED); // the message of the customer is not for the admins

        waitFor(admin, "event:order\ndata: {\"orderId\":10001}\n\n");
        waitFor(otherAdmin, "event:order\ndata: {\"orderId\":10001}\n\n");
        waitFor(customer, "KD-10001 is packed");
        assertFalse(customer.getContentAsString().contains("event:order"));
        assertFalse(admin.getContentAsString().contains("event:message"));
    }

    @Test
    void aSilentConnectionShowsThatItStillWorks() throws Exception {
        waitFor(openPage("customer-1"), "event:still-here\ndata: {}\n\n");
    }

    @Test
    void oneCustomerCannotTakeAllConnections() throws Exception {
        for (int i = 0; i < 20; i++) {
            openPage("customer-1");
        }
        assertThrows(ResponseStatusException.class, () -> liveMessages.open("customer-1", inFiveMinutes()));

        openPage("customer-2");
        openPage("customer-3"); // number 22 is the last one for all customers together
        assertThrows(ResponseStatusException.class, () -> liveMessages.open("customer-4", inFiveMinutes()));
    }

    @Test
    void theConnectionEndsWithTheLogin() {
        SseEmitter connection = liveMessages.open("customer-1", inFiveMinutes());

        // Five minutes, and the extra minute in which Spring still accepts the token
        assertEquals(360, Math.round(connection.getTimeout() / 1000.0));
    }

    private MockHttpServletResponse openPage(String customerId) throws Exception {
        return openPage("/stream", customerId);
    }

    private MockHttpServletResponse openPage(String path, String userId) throws Exception {
        return mockMvc.perform(get(path).param("userId", userId)).andReturn().getResponse();
    }

    /** The messages come from other threads, so they need a moment. */
    private void waitFor(MockHttpServletResponse response, String text) throws Exception {
        for (int i = 0; i < 100 && !response.getContentAsString().contains(text); i++) {
            Thread.sleep(50);
        }
        assertTrue(response.getContentAsString().contains(text), response.getContentAsString());
    }

    private static Instant inFiveMinutes() {
        return Instant.now().plus(Duration.ofMinutes(5));
    }

    @RestController
    private record TestController(LiveMessages liveMessages) {

        @GetMapping("/stream")
        SseEmitter watch(@RequestParam String userId) {
            return liveMessages.open(userId, inFiveMinutes());
        }

        @GetMapping("/admin-stream")
        SseEmitter watchOrders(@RequestParam String userId) {
            return liveMessages.openForAdmin(userId, inFiveMinutes());
        }
    }
}
