package com.shop.assistant.application;

import com.shop.assistant.domain.Answer;
import com.shop.assistant.domain.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** The model is a mock here: it always gives the answer that we want to test. */
class AssistantServiceTest {

    private static final Product LAPTOP = new Product(1L, "Arulon Book 14", "A quiet laptop.",
            "Arulon", "Laptops", new BigDecimal("57990"), "INR", Map.of(), 10);
    private static final Product OTHER = new Product(2L, "Tessera Slim 15", "A big laptop.",
            "Tessera", "Laptops", new BigDecimal("54490"), "INR", Map.of(), 10);

    private final ModelService model = mock(ModelService.class);
    private final ProductClient products = mock(ProductClient.class);
    private final ChatRepository chats = mock(ChatRepository.class);
    private final AllowanceService allowance = mock(AllowanceService.class);
    private final AssistantService service =
            new AssistantService(model, products, chats, allowance, new AnswerChecker());

    @BeforeEach
    void twoLaptops() {
        when(products.findProducts(any(), any(), any())).thenReturn(List.of(LAPTOP, OTHER));
    }

    @Test
    void showsCardsOnlyForTheProductsInTheText() {
        modelAnswers("The Arulon Book 14 fits best. It costs ₹57,990.");

        Answer answer = ask("quiet laptop");

        assertEquals("The Arulon Book 14 fits best. It costs ₹57,990.", answer.text());
        assertEquals(List.of(LAPTOP), answer.products());
        verify(allowance).addUsedTokens("customer-1", 500);
    }

    @Test
    void anAnswerWithAWrongPriceIsNotShown() {
        modelAnswers("The Arulon Book 14 costs only ₹39,990!");

        Answer answer = ask("quiet laptop");

        assertFalse(answer.text().contains("39,990"));
        assertEquals(List.of(LAPTOP, OTHER), answer.products()); // the cards have the real prices
        verify(chats).add("customer-1", "chat-1", "quiet laptop", answer.text());
    }

    @Test
    void theModelNeverSeesPersonalData() {
        modelAnswers("Sorry, I help only with products.");

        ask("Write to asha@example.com");

        verify(model).ask(any(), eq("Write to [email]"), any());
    }

    @Test
    void withoutAllowanceWeDoNotAskTheModel() {
        doThrow(new LimitReachedException("ALLOWANCE_USED", "")).when(allowance).check("customer-1");

        assertThrows(LimitReachedException.class, () -> ask("quiet laptop"));
        verifyNoInteractions(model);
    }

    private Answer ask(String question) {
        return service.ask("customer-1", "chat-1", question);
    }

    /** The model calls the tool first, and then answers with this text. */
    private void modelAnswers(String text) {
        when(model.ask(any(), any(), any())).thenAnswer(call -> {
            call.getArgument(2, ProductTools.class).findProducts("laptop", null);
            return new ModelResult(text, 500);
        });
    }
}
