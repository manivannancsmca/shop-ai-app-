package com.shop.payment.razorpay;

import com.shop.payment.application.InvalidSignatureException;
import com.shop.payment.application.PaymentProvider;
import com.shop.payment.application.PaymentUpdateService;
import com.shop.payment.application.ProviderStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RazorpayWebhookControllerTest {

    private static final String SECRET = "a-secret-only-for-this-test";
    private static final String PAID = """
            {"entity":"event","event":"payment.captured","contains":["payment"],
             "payload":{"payment":{"entity":{"id":"pay_1","status":"captured","order_id":"order_1"}}}}""";

    private final RazorpayOrderRepository repository = mock(RazorpayOrderRepository.class);
    private final PaymentProvider provider = mock(PaymentProvider.class);
    private final PaymentUpdateService updates = mock(PaymentUpdateService.class);

    @Test
    void asksRazorpayForTheResult() {
        when(repository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(new RazorpayOrder("ref-1", "order_1")));
        when(provider.getStatus("ref-1")).thenReturn(ProviderStatus.SUCCEEDED);

        controller(SECRET).receive(RazorpayWebhookController.sign(PAID, SECRET), PAID);

        verify(updates).saveResult("ref-1", ProviderStatus.SUCCEEDED);
    }

    @Test
    void refusesAMessageThatIsNotFromRazorpay() {
        String signature = RazorpayWebhookController.sign(PAID, "another-secret");

        assertThrows(InvalidSignatureException.class, () -> controller(SECRET).receive(signature, PAID));
        verifyNoInteractions(updates);
    }

    @Test
    void refusesEveryMessageWithoutASecret() {
        assertThrows(InvalidSignatureException.class, () -> controller("").receive("", PAID));
        verifyNoInteractions(updates);
    }

    @Test
    void ignoresOtherMessages() {
        String other = "{\"event\":\"settlement.processed\",\"payload\":{\"settlement\":{}}}";

        controller(SECRET).receive(RazorpayWebhookController.sign(other, SECRET), other);

        verifyNoInteractions(updates);
    }

    @Test
    void bothKeysAreNeeded() {
        assertThrows(IllegalArgumentException.class, () -> new RazorpaySettings("http://x", "rzp_test_1", "", ""));
        assertEquals("rzp_test_1", new RazorpaySettings("http://x", " rzp_test_1 ", "s", "").getKeyId());
    }

    private RazorpayWebhookController controller(String secret) {
        return new RazorpayWebhookController(new RazorpaySettings("http://x", "rzp_test_1", "key-secret", secret),
                repository, provider, updates, JsonMapper.builder().build());
    }
}
