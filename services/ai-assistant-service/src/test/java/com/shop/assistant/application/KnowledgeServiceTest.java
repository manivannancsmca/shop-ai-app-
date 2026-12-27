package com.shop.assistant.application;

import com.shop.assistant.domain.ChatMessage;
import com.shop.assistant.domain.Evidence;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class KnowledgeServiceTest {

    private static final Evidence COST = new Evidence(1L, 1, "Delivery", "Cost",
            "Delivery is free for every order in India.");
    private static final Evidence TIME = new Evidence(1L, 1, "Delivery", "Delivery time",
            "Big cities get the parcel in 2 to 4 working days.");

    private final KnowledgeClient client = mock(KnowledgeClient.class);
    private final KnowledgeService service = new KnowledgeService(client);

    @Test
    void theSourcesArePartsWithTheWordsOfTheAnswer() {
        assertEquals(List.of(COST), service.findSources("Delivery is free in India.", List.of(TIME, COST)));
        assertEquals(List.of(TIME), service.findSources("It takes 2 to 4 working days.", List.of(COST, TIME)));
        assertEquals(List.of(COST, TIME), service.findSources("No.", List.of(COST, TIME)));
    }

    @Test
    void aFollowUpIsSearchedTogetherWithTheLastQuestions() {
        service.findRules("And how long do I have?", List.of(new ChatMessage(true, "Can I return a laptop?")));

        verify(client).search("Can I return a laptop? And how long do I have?");
    }

    @Test
    void aNewTopicIsSearchedAlone() {
        List<ChatMessage> old = List.of(new ChatMessage(true, "Can I return a laptop?"));

        service.findRules("I need headphones", old);

        verify(client).search("I need headphones");
        verifyNoMoreInteractions(client);
    }

    @Test
    void afterAnErrorItDoesNotSearchAgainForSomeTime() {
        when(client.search(anyString())).thenThrow(new ServiceUnavailableException("No answer", null));

        assertThrows(ServiceUnavailableException.class, () -> service.findRules("Is delivery free?", List.of()));
        assertThrows(ServiceUnavailableException.class, () -> service.findRules("Can I pay with UPI?", List.of()));
        verify(client, times(1)).search(anyString());
    }

    /** rag-service refuses a longer text. Then we would search nothing for 30 seconds, for all customers. */
    @Test
    void aFollowUpAfterLongQuestionsIsNotTooLongForTheSearch() {
        String longQuestion = "Can I return a laptop? ".repeat(21).strip(); // almost 500 letters, the longest question

        service.findRules("And how long do I have?",
                List.of(new ChatMessage(true, longQuestion), new ChatMessage(true, longQuestion)));

        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(client, atLeastOnce()).search(text.capture());
        String first = text.getAllValues().get(0);
        assertTrue(first.length() <= 800, "It has " + first.length() + " letters");
        assertTrue(first.endsWith("Can I return a laptop? And how long do I have?"));
    }

    @Test
    void knowsQuestionsAboutRulesWithoutTheSearch() {
        List<ChatMessage> old = List.of(new ChatMessage(true, "Is delivery free?"));

        assertTrue(service.isAboutRules("Can I pay with UPI?", List.of()));
        assertTrue(service.isAboutRules("And how long does it take?", old));
        assertTrue(service.isAboutRules("And how long does it take to a small village?", old));
        assertFalse(service.isAboutRules("Which milk is good for coffee?", old));
    }

    /** Without this, "How much is it?" found the price of gift wrapping. */
    @Test
    void thePriceAndStockOfTheLastProductAreNotSearched() {
        List<ChatMessage> old = List.of(new ChatMessage(true, "Which laptop is light?"));

        assertEquals(List.of(), service.findRules("How much is it?", old).evidence());
        assertEquals(List.of(), service.findRules("Is it in stock?", old).evidence());
        verifyNoInteractions(client);
    }

    @Test
    void addsTheTimeForAllOtherPlaces() {
        List<Evidence> sources = List.of(new Evidence(1L, 1, "Delivery", "Delivery time",
                "We pack an order within 1 working day. Big cities get the parcel in 2 to 4 working days. "
                        + "All other places get it in 4 to 7 working days."));

        assertEquals("Big cities get it in 2 to 4 days. All other places get it in 4 to 7 working days.",
                service.addOtherCase("Big cities get it in 2 to 4 days.", sources));
        // These answers need nothing more
        for (String answer : List.of("A village gets it in 4 to 7 days.", "We pack it within 1 working day.",
                "2 to 4 days in big cities, and 4 to 7 days in all other places.")) {
            assertEquals(answer, service.addOtherCase(answer, sources));
        }
    }

    @Test
    void howToCancelGetsOnlyTheSectionAboutIt() {
        Evidence address = new Evidence(1L, 1, "Delivery", "Change the address",
                "Cancel the order before it is shipped, and order again with the right address.");
        Evidence cancel = new Evidence(2L, 1, "Payment", "Cancel an order",
                "You can cancel an order on its page until we ship it.");
        when(client.search(anyString())).thenReturn(List.of(address, cancel));

        assertEquals(List.of(cancel),
                service.findRules("How can I cancel my order before it is shipped?", List.of()).evidence());
        // This asks for the money, so the model gets everything
        assertEquals(List.of(address, cancel),
                service.findRules("How can I get my money after I cancel an order?", List.of()).evidence());
    }

    @Test
    void theWordsOfTheQuestionDecideBetweenTwoGoodSources() {
        Evidence time = new Evidence(1L, 1, "Returns", "Time to return",
                "You can return a product within 10 days after the delivery.");
        Evidence packed = new Evidence(2L, 1, "Warranty", "Packed food",
                "Every pack has a date. If it is too old, you can return it within 10 days after the delivery.");

        assertEquals(packed, service.findBestSource("You can return it within 10 days after the delivery.",
                "The date on the pack is over. What can I do?", List.of(time, packed)));
    }

    /** The customer says "used", our rule says "opened". */
    @Test
    void aUsedOrWrongProductGetsOnlyTheRuleAboutIt() {
        Evidence time = new Evidence(1L, 1, "Returns", "Time to return",
                "You can return a product within 10 days after the delivery.");
        Evidence opened = new Evidence(1L, 1, "Returns", "Opened products",
                "We take back products only if the pack is still closed. If a product is damaged or not the one "
                        + "you ordered, you can return it even if you opened it.");
        when(client.search(anyString())).thenReturn(List.of(time, opened));
        // Also in an old chat: the question makes sense alone
        List<ChatMessage> old = List.of(new ChatMessage(true, "Do you have milk?"));

        assertEquals(List.of(opened), service.findRules("I used the soap. Can I return it?", old).evidence());
        assertEquals(List.of(opened),
                service.findRules("You sent me the wrong product. Can I return it?", old).evidence());
        verify(client).search("I used the soap. Can I return it? opened product");
    }

    /** An admin can change our documents. Then we search as always. */
    @Test
    void withoutARuleAboutOpenedProductsTheModelGetsEverything() {
        when(client.search(anyString())).thenReturn(List.of(COST, TIME));

        assertEquals(List.of(COST, TIME), service.findRules("Can I return a used product?", List.of()).evidence());
        verify(client).search("Can I return a used product?");
    }
}
