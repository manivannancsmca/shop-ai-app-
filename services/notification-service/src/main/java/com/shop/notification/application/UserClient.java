package com.shop.notification.application;

import java.util.List;

/** Asks identity-service who a customer is, and who the admins are. */
public interface UserClient {

    UserInfo getUser(String customerId);

    List<String> getAdminIds();
}
