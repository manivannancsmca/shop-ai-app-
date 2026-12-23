package com.shop.notification.application;

/** Asks identity-service who a customer is. */
public interface UserClient {

    UserInfo getUser(String customerId);
}
