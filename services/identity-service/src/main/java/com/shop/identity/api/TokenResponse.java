package com.shop.identity.api;

/** Send the access token with every call, in the header "Authorization: Bearer ...". */
public record TokenResponse(String accessToken, long expiresInSeconds) {
}
