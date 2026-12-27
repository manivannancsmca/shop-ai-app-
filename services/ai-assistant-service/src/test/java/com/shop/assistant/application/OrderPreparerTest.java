package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.PreparedOrder;
import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderPreparerTest {

    private static final Product MOUSE = product(1L, "Drift mouse");
    private static final Product MOUSE_PRO = product(2L, "Drift mouse Pro");

    private final CommerceClient shop = mock(CommerceClient.class);
    private final ChatRepository chats = mock(ChatRepository.class);
    private final SettingsService settings = mock(SettingsService.class);
    private final OrderPreparer preparer = new OrderPreparer(shop, new ProductFinder(shop, chats), settings);

    @BeforeEach
    void everythingIsOn() {
        when(settings.get()).thenReturn(new AssistantSettings(true, true, true, true, 100_000));
    }

    @Test
    void preparesTheProductOfTheLastAnswer() {
        when(chats.findLastProducts("customer-1", "chat-1")).thenReturn(List.of("Drift mouse"));
        when(shop.findProducts("token-1", "Drift mouse", null, null)).thenReturn(List.of(MOUSE_PRO, MOUSE));
        when(shop.prepareOrder("token-1", 1L, 2)).thenReturn(new PreparedOrder("quote-1", null));

        assertEquals("quote-1", prepare("Order two of these").quoteId());
    }

    @Test
    void takesTheProductWithTheLongerName() {
        when(shop.findProducts(any(), any(), any(), any())).thenReturn(List.of(MOUSE, MOUSE_PRO));
        when(shop.prepareOrder("token-1", 2L, 1)).thenReturn(new PreparedOrder("quote-1", null));

        assertEquals("quote-1", prepare("Buy the Drift mouse Pro").quoteId());
    }

    @Test
    void asksIfThereAreSeveralProducts() {
        when(chats.findLastProducts("customer-1", "chat-1")).thenReturn(List.of("Drift mouse", "Drift mouse Pro"));
        when(shop.findProducts("token-1", "Drift mouse", null, null)).thenReturn(List.of(MOUSE));
        when(shop.findProducts("token-1", "Drift mouse Pro", null, null)).thenReturn(List.of(MOUSE_PRO));

        assertEquals(BuyQuestion.WHICH_ONE, prepare("I want to buy it").text());
        verify(shop, never()).prepareOrder(any(), any(), anyInt());
    }

    @Test
    void showsTheProblemOfTheShop() {
        when(shop.findProducts(any(), any(), any(), any())).thenReturn(List.of(MOUSE));
        when(shop.prepareOrder(eq("token-1"), eq(1L), anyInt())).thenReturn(new PreparedOrder(null, "Not enough stock."));

        Answer answer = prepare("Buy 9 Drift mouse");

        assertEquals("Not enough stock.", answer.text());
        assertNull(answer.quoteId());
    }

    @Test
    void anUnknownProductIsNotPrepared() {
        assertNull(prepare("I want to buy headphones"));
    }

    @Test
    void aGuestGetsTheProductCardAndNoOrder() {
        when(shop.findProducts(any(), any(), any(), any())).thenReturn(List.of(MOUSE));

        Answer answer = preparer.prepare(Customer.guest("10.0.0.1"), "chat-1",
                BuyQuestion.find("Buy the Drift mouse", List.of()));

        assertEquals(List.of(MOUSE), answer.products());
        assertTrue(answer.text().contains("cart"));
        assertNull(answer.quoteId());
        verify(shop, never()).prepareOrder(any(), any(), anyInt());
    }

    private Answer prepare(String question) {
        return preparer.prepare(new Customer("customer-1", "token-1"), "chat-1", BuyQuestion.find(question, List.of()));
    }

    private static Product product(Long id, String name) {
        return new Product(id, name, "", "Drift", "Keyboards and mice", new BigDecimal("1299"), "INR", Map.of(), 10, 4.3, 12);
    }
}
