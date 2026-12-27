package com.shop.assistant.application;

import com.shop.assistant.domain.AdminTopic;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminStatusFinderTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "all", value = {
            "ORDERS    | Which orders must be packed?            | CONFIRMED",
            "ORDERS    | Which orders are not packed yet?        | CONFIRMED",
            "ORDERS    | Which orders are packed?                | PACKED",
            "ORDERS    | Which orders are packed but not shipped? | PACKED",
            "ORDERS    | Which orders are not shipped yet?       | CONFIRMED",
            "ORDERS    | Orders on their way to the customer     | SHIPPED",
            "ORDERS    | Which parcels are not delivered yet?    | SHIPPED",
            "ORDERS    | List all delivered orders               | DELIVERED",
            "ORDERS    | Show me the canceled orders             | CANCELLED",
            "ORDERS    | Which orders wait for payment?          | STOCK_RESERVED",
            "ORDERS    | Are there stuck orders?                 | STUCK",
            "ORDERS    | orders of Priya Sharma                  | all",
            "RETURNS   | Are there returns to decide?            | REQUESTED",
            "RETURNS   | Which returned products are on their way? | ACCEPTED",
            "RETURNS   | Show the refused returns                | REFUSED",
            "PAYMENTS  | Did any payment fail?                   | FAILED",
            "PAYMENTS  | How much did we refund?                 | REFUNDED",
            "PAYMENTS  | Which refunds are not finished?         | REFUND_PENDING",
            "PAYMENTS  | payments without an answer              | UNKNOWN",
            "PAYMENTS  | List all payments                       | all",
            "PRODUCTS  | Which products are not published yet?   | DRAFT",
            "PRODUCTS  | Which products are no longer sold?      | RETIRED",
            "STOCK     | What is sold out?                       | LOW",
            "STOCK     | How many bananas do we have?            | all",
            "CUSTOMERS | Who is blocked?                         | BLOCKED",
            "QUESTIONS | Which questions are not answered?       | OPEN",
            "REVIEWS   | Show me bad reviews                     | BAD",
            "REVIEWS   | Which reviews are hidden?               | HIDDEN",
            "SALES     | How many cancelled orders?              | all"})
    void findsTheFilterOfTheList(AdminTopic topic, String question, String status) {
        assertEquals(status, AdminStatusFinder.find(topic, question));
    }
}
