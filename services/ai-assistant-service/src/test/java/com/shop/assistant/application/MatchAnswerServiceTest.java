package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MatchAnswerServiceTest {

    private static final Product RICE = product(1L, "Basmati Rice");
    private static final Product FISH = product(2L, "Whole Sea Fish");
    private static final Product CHICKEN = product(3L, "Chicken Breast");

    private final CommerceClient shop = mock(CommerceClient.class);
    private final ChatRepository chats = mock(ChatRepository.class);
    private final MatchAnswerService service = new MatchAnswerService(new ProductFinder(shop, chats), shop);

    @Test
    void namesTheProductsOfOurTeam() {
        when(shop.findProducts(any(), eq("rice"), any(), any())).thenReturn(List.of(RICE, FISH));
        when(shop.findMatches(any(), eq(1L))).thenReturn(List.of(CHICKEN, FISH));

        Answer answer = ask("rice");

        assertEquals("Our team thinks that these go well with the Basmati Rice: Chicken Breast, Whole Sea Fish.",
                answer.text());
        assertEquals(List.of(CHICKEN, FISH), answer.products());
    }

    @Test
    void withItMeansTheLastProduct() {
        when(shop.findProducts(any(), eq("it"), any(), any())).thenReturn(List.of(FISH));
        when(chats.findLastProducts(any(), any())).thenReturn(List.of("Basmati Rice"));
        when(shop.findProducts(any(), eq("Basmati Rice"), any(), any())).thenReturn(List.of(RICE));
        when(shop.findMatches(any(), eq(1L))).thenReturn(List.of(CHICKEN));

        assertEquals(List.of(CHICKEN), ask("it").products());
    }

    @Test
    void saysThatWeDoNotKnow() {
        when(shop.findProducts(any(), eq("rice"), any(), any())).thenReturn(List.of(RICE));
        when(shop.findMatches(any(), any())).thenReturn(List.of());

        assertEquals("Our team has not chosen products that go well with the Basmati Rice yet.", ask("rice").text());
    }

    @Test
    void anUnknownProductNeedsTheSearch() {
        when(shop.findProducts(any(), any(), any(), any())).thenReturn(List.of(RICE));

        assertNull(ask("a party"));
    }

    private Answer ask(String productText) {
        return service.answer(new Customer("customer-1", "token"), "chat-1", new MatchQuestion(productText));
    }

    private static Product product(Long id, String name) {
        return new Product(id, name, "Good.", "Kadai", "Pantry & Staples", new BigDecimal("320"), "INR", Map.of(), 10,
                null, 0);
    }
}
