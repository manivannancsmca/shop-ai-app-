package com.shop.notification.application;

import java.util.List;

/** Asks Kafka how far the services are with their messages. */
public interface WaitingMessagesClient {

    List<WaitingMessages> readAll();
}
