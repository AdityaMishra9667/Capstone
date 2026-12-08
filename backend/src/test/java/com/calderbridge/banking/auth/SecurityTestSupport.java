package com.calderbridge.banking.auth;

import com.calderbridge.banking.auth.config.SecurityConfig;
import com.calderbridge.banking.auth.service.JwtService;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;

/**
 * The real security rules and token code with a clock the test controls. Tests that use it declare a mock
 * {@code AppUserRepository} and set {@link #SECRET_PROPERTY}.
 */
@TestConfiguration
@Import({SecurityConfig.class, JwtService.class})
public class SecurityTestSupport {

    public static final String SECRET = "test-secret-test-secret-test-secret-0123456789";
    public static final String SECRET_PROPERTY = "calderbridge.jwt.secret=" + SECRET;

    @Bean
    public MutableClock clock() {
        return new MutableClock(Instant.parse("2026-03-02T10:00:00Z"));
    }

    @Bean
    public Clock clockAlias(MutableClock clock) {
        return clock;
    }
}
