package com.calderbridge.banking.auth.web.dto;

import java.time.Instant;

/** A bearer token and who it belongs to. */
public class LoginResponse {

    private String token;
    private String tokenType = "Bearer";
    private Instant expiresAt;
    private UserResponse user;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public UserResponse getUser() {
        return user;
    }

    public void setUser(UserResponse user) {
        this.user = user;
    }
}
