package com.calderbridge.banking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * The one place "now" comes from. Services take a {@link Clock} instead of calling
 * {@code Instant.now()}, so a rule that depends on the time can be tested at a chosen instant.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
