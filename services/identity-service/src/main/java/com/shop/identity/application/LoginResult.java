package com.shop.identity.application;

/** The two tokens a browser gets after login. */
public record LoginResult(String accessToken, String refreshToken) {
}
