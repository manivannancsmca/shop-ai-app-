package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Order;
import com.shop.assistant.domain.OrderReturn;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReturnAnswerServiceTest {

    private static final Order ORDER = new Order(7L, "KD-7", "DELIVERED", "The parcel arrived.", Instant.EPOCH,
            Instant.EPOCH, List.of(), new BigDecimal("500.00"), "INR", null, null, null);

    private final CommerceClient shop = mock(CommerceClient.class);
    private final SettingsService settings = mock(SettingsService.class);
    private final ReturnAnswerService service = new ReturnAnswerService(shop, settings);

    @BeforeEach
    void ordersAreOn() {
        when(settings.get()).thenReturn(new AssistantSettings(true, true, true, true, 100_000));
        when(shop.getMyOrders("token-1", "KD-7")).thenReturn(List.of(ORDER));
    }

    @Test
    void everyStatusHasItsOwnText() {
        assertEquals("Your return R-1 (2 x Rice): Our team has not answered yet. Please keep the product until you get our email.",
                textFor("REQUESTED", null));
        assertEquals("Your return R-1 (2 x Rice): We accepted it. Write R-1 on the box and give it to the courier. "
                + "When it is here, we send you ₹200.", textFor("ACCEPTED", null));
        assertEquals("Your return R-1 (2 x Rice): The parcel is on its way to us with Blue Dart, tracking number BD-5. "
                + "When it is here, we send you ₹200.", textFor("ACCEPTED", "BD-5"));
        assertEquals("Your return R-1 (2 x Rice): The product arrived. We are sending you ₹200.", textFor("REFUND_PENDING", "BD-5"));
        assertEquals("Your return R-1 (2 x Rice): It is finished. We sent you ₹200.", textFor("REFUNDED", "BD-5"));
        assertEquals("Your return R-1 (2 x Rice): We could not accept it. Our team wrote: The pack was open.", textFor("REFUSED", null));
    }

    @Test
    void anAmountWithPaiseHasTwoDecimals() {
        returnsAre(new OrderReturn("R-1", "KD-7", "Rice", 1, "REFUNDED", new BigDecimal("99.5000"), "INR", null, null, null));

        assertTrue(ask("Where is my return?").text().endsWith("We sent you ₹99.50."));
    }

    @Test
    void theOrderIsBelowTheText() {
        returnsAre(aReturn("R-1", "REQUESTED"));

        assertEquals(List.of(ORDER), ask("Where is my return?").orders());
    }

    @Test
    void finishedReturnsAreNotImportant() {
        returnsAre(aReturn("R-3", "REFUNDED"), aReturn("R-2", "REQUESTED"), aReturn("R-1", "REFUND_PENDING"));

        String text = ask("Where is my return?").text();
        assertTrue(text.startsWith("Your return R-2 ") && text.contains("\nYour return R-1 ") && !text.contains("R-3"));
        assertEquals(3, ask("Show my returns").text().lines().count());
    }

    @Test
    void ifAllAreFinishedTheCustomerSeesTheNewestOne() {
        returnsAre(aReturn("R-3", "REFUNDED"), aReturn("R-2", "REFUSED"));

        assertTrue(ask("Where is my return?").text().startsWith("Your return R-3 "));
        assertTrue(ask("What about R-2?").text().startsWith("Your return R-2 "));
    }

    @Test
    void withoutAReturnItSaysSo() {
        assertTrue(ask("Where is my return?").text().startsWith("You have no returns."));

        returnsAre(aReturn("R-1", "REQUESTED"));
        assertTrue(ask("Where is R-99?").text().startsWith("I cannot find this return in your account."));
    }

    @Test
    void theAdminCanSwitchItOff() {
        when(settings.get()).thenReturn(new AssistantSettings(true, false, true, true, 100_000));

        assertTrue(ask("Where is my return?").text().startsWith("I cannot look at returns at the moment."));
        verifyNoInteractions(shop);
    }

    private Answer ask(String question) {
        return service.answer(new Customer("customer-1", "token-1"), ReturnStatusQuestion.find(question));
    }

    private String textFor(String status, String trackingNumber) {
        String answer = status.equals("REFUSED") ? "The pack was open." : null;
        returnsAre(new OrderReturn("R-1", "KD-7", "Rice", 2, status, new BigDecimal("200.00"), "INR", answer,
                trackingNumber == null ? null : "Blue Dart", trackingNumber));
        return ask("Where is my return?").text();
    }

    private void returnsAre(OrderReturn... returns) {
        when(shop.getMyReturns(any())).thenReturn(List.of(returns));
    }

    private static OrderReturn aReturn(String number, String status) {
        return new OrderReturn(number, "KD-7", "Rice", 1, status, new BigDecimal("100.00"), "INR", null, null, null);
    }
}
