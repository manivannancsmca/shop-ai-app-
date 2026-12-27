package com.shop.assistant.domain;

/** What an admin can ask about. The website shows the data of each topic. */
public enum AdminTopic {
    SALES,
    BEST_SELLERS,
    VISITORS,
    TODO,         // all the work that waits
    ORDER,        // one order with its number
    ORDERS,
    RETURNS,
    PAYMENTS,
    STOCK,
    PRODUCTS,
    COUPONS,
    CUSTOMERS,
    QUESTIONS,    // from customers to our team
    REVIEWS,
    DELIVERY,
    ALERTS,
    MESSAGES,     // Kafka messages that failed
    AI,           // how much customers use Ask Kadai
    DOCUMENTS,
    SEARCH,       // only a name, like "rice" or "Ravi Kumar". It can be a product or a customer
    OTHER         // nothing about our shop
}
