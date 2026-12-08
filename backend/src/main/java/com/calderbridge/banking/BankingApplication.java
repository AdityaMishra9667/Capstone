package com.calderbridge.banking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Calderbridge Bank customer-onboarding module.
 *
 * <p>Component scanning starts here, one level above {@code onboarding}, so a new slice added
 * alongside it is picked up without editing this class.
 */
@SpringBootApplication
public class BankingApplication {

    public static void main(String[] args) {
        SpringApplication.run(BankingApplication.class, args);
    }
}
