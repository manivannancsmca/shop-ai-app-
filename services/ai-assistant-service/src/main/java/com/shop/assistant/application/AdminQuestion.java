package com.shop.assistant.application;

import com.shop.assistant.domain.AdminTopic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * What we understood of a question of an admin. There is no data of the shop in here: the website reads it from the
 * normal admin APIs, with the login of the admin.
 *
 * @param sure false: the website asks the admin which topic is right
 * @param others up to three more topics that are possible
 * @param howTo the admin wants to do something, for example "How do I create a coupon?"
 * @param from the first day, or null if the question has no days
 * @param status for example "SHIPPED", or null. AdminStatusFinder has all of them
 * @param minPrice the lowest price that is right, or null. For "above 100" it is 100.01. See PriceFinder
 * @param maxPrice the highest price that is right, or null. For "below 150" it is 149.99
 * @param priceOrder CHEAPEST or MOST_EXPENSIVE: what comes first in the list. Null if the question does not say it
 * @param word what we search in the list, for example the name of a product. Empty if there is nothing to search
 * @param unusedNumber a number in the question that no filter uses, for example "5" in "less than 5 pieces",
 *                     or the size "5 kg". Or null
 */
public record AdminQuestion(AdminTopic topic, boolean sure, List<AdminTopic> others, boolean howTo,
                            LocalDate from, LocalDate to, String status,
                            BigDecimal minPrice, BigDecimal maxPrice, String priceOrder, String word,
                            String unusedNumber) {
}
