package com.calderbridge.banking.lending.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * How the stub bureau behaves ({@code calderbridge.bureau.*} in {@code application.yml}). The National Insurance
 * numbers listed under {@code slow} answer after {@code slow-delay}; those under {@code unavailable} never answer
 * and fail after {@code unavailable-delay}. Tests set both delays to zero.
 */
@Component
@ConfigurationProperties("calderbridge.bureau")
public class BureauProperties {

    private Duration slowDelay = Duration.ofSeconds(4);
    private Duration unavailableDelay = Duration.ofSeconds(1);
    private List<String> slow = new ArrayList<>();
    private List<String> unavailable = new ArrayList<>();

    public Duration getSlowDelay() {
        return slowDelay;
    }

    public void setSlowDelay(Duration slowDelay) {
        this.slowDelay = slowDelay;
    }

    public Duration getUnavailableDelay() {
        return unavailableDelay;
    }

    public void setUnavailableDelay(Duration unavailableDelay) {
        this.unavailableDelay = unavailableDelay;
    }

    public List<String> getSlow() {
        return slow;
    }

    public void setSlow(List<String> slow) {
        this.slow = slow;
    }

    public List<String> getUnavailable() {
        return unavailable;
    }

    public void setUnavailable(List<String> unavailable) {
        this.unavailable = unavailable;
    }
}
