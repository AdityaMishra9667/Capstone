package com.calderbridge.banking.auth;

import com.calderbridge.banking.auth.config.JwtProperties;
import com.calderbridge.banking.auth.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtPropertiesTest {

    private static final String MESSAGE = "CALDERBRIDGE_JWT_SECRET must be set and at least 32 bytes long";

    @Configuration
    @EnableConfigurationProperties(JwtProperties.class)
    static class KeyOnly {
        @Bean
        SecretKey key(JwtProperties properties) {
            return new SecurityConfig().jwtSigningKey(properties);
        }
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(KeyOnly.class);

    @Test
    void missingBlankOrShortSecret_failsStartup() {
        runner.run(context -> assertThat(context).hasFailed()
                .getFailure().rootCause().hasMessage(MESSAGE));
        runner.withPropertyValues("calderbridge.jwt.secret=").run(context -> assertThat(context).hasFailed()
                .getFailure().rootCause().hasMessage(MESSAGE));
        runner.withPropertyValues("calderbridge.jwt.secret=" + "x".repeat(31))
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessage(MESSAGE));
    }

    @Test
    void aSecretOfThirtyTwoBytes_starts() {
        runner.withPropertyValues("calderbridge.jwt.secret=" + "x".repeat(32))
                .run(context -> assertThat(context).hasNotFailed().hasSingleBean(SecretKey.class));
    }

    @Test
    void theLengthIsCountedInBytes_notCharacters() {
        JwtProperties enough = new JwtProperties();
        enough.setSecret("é".repeat(16));
        assertThat(enough.signingKey().getAlgorithm()).isEqualTo("HmacSHA256");

        JwtProperties tooShort = new JwtProperties();
        tooShort.setSecret("é".repeat(15));
        assertThatThrownBy(tooShort::signingKey).hasMessage(MESSAGE);
    }
}
