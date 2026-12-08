package com.calderbridge.banking.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * The signing secret for login tokens. It comes from the {@code CALDERBRIDGE_JWT_SECRET}
 * environment variable and has no default anywhere in the repository.
 */
@ConfigurationProperties("calderbridge.jwt")
public class JwtProperties {

    static final int MIN_SECRET_BYTES = 32;

    private String secret = "";

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    /** The HS256 key, or an exception that stops the application from starting. */
    public SecretKey signingKey() {
        if (secret == null || secret.isBlank()
                || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "CALDERBRIDGE_JWT_SECRET must be set and at least 32 bytes long");
        }
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
