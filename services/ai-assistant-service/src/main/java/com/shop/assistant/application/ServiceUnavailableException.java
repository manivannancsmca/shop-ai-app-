package com.shop.assistant.application;

/** The AI model or another service did not answer. The API returns 503 Service Unavailable. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
