package com.shop.assistant.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReturnQuestionTest {

    @ParameterizedTest
    @ValueSource(strings = {"I already used half of the rice. Can I send it back?",
            "I ate some of the biscuits. Can I return them?", "I tried the soap once. Can I give it back?",
            "Can I return a used product?", "I drank half of the juice. Can I get my money back?"})
    void theCustomerUsedIt(String question) {
        assertEquals(ReturnQuestion.USED, ReturnQuestion.find(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"You sent me the wrong product. Can I return it?", "I got the wrong item. What can I do?",
            "I received a different product. Can I send it back?", "This is not what I ordered. Can I return it?",
            "You delivered the wrong rice. What should I do?",
            "I used it, but it is the wrong product. Can I return it?"})
    void theCustomerGotTheWrongProduct(String question) {
        assertEquals(ReturnQuestion.WRONG_PRODUCT, ReturnQuestion.find(question));
    }

    @ParameterizedTest
    @ValueSource(strings = {"I gave you the wrong address. What can I do?",
            "My parcel was delivered to the wrong address. What can I do?",
            "I used a coupon. Can I get my money back?", "I tried to pay by card. Can I get a refund?",
            "I got the wrong price. What can I do?", "The milk is spoiled. What can I do?",
            "Can I return a product after 12 days?", "You sent me the wrong milk. Who pays for the return?"})
    void asksForSomethingElse(String question) {
        assertNull(ReturnQuestion.find(question));
    }
}
