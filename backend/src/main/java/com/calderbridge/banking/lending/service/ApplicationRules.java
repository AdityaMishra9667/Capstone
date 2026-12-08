package com.calderbridge.banking.lending.service;

import com.calderbridge.banking.config.MoneyJson;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.Product;
import com.calderbridge.banking.lending.repository.LoanApplicationRepository;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import com.calderbridge.banking.onboarding.service.FieldValidationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * The rules about an application's fields that need the product, the customer or the database. Bean Validation on
 * the request has already checked the shape (present, two decimal places, at least a penny).
 */
@Component
public class ApplicationRules {

    private final LoanApplicationRepository applicationRepository;

    public ApplicationRules(LoanApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    public void checkAmount(Product product, BigDecimal amount) {
        if (amount.compareTo(product.minAmount()) < 0 || amount.compareTo(product.maxAmount()) > 0) {
            throw new FieldValidationException("requestedAmount", "A " + product.label().toLowerCase()
                    + " is between " + MoneyJson.pounds(product.minAmount()) + " and "
                    + MoneyJson.pounds(product.maxAmount()) + ".");
        }
    }

    public void checkTerm(Product product, int termMonths) {
        if (termMonths < product.minTermMonths() || termMonths > product.maxTermMonths()) {
            throw new FieldValidationException("termMonths", "A " + product.label().toLowerCase() + " runs for "
                    + product.minTermMonths() + " to " + product.maxTermMonths() + " months.");
        }
    }

    /** What underwriting agrees can never be more than the customer asked for. */
    public void checkAgreed(BigDecimal agreedAmount, BigDecimal requestedAmount) {
        if (agreedAmount != null && agreedAmount.compareTo(requestedAmount) > 0) {
            throw new FieldValidationException("agreedAmount", "The agreed amount cannot be more than the "
                    + MoneyJson.pounds(requestedAmount) + " requested.");
        }
    }

    /** A closed account takes no new lending. */
    public void requireCustomerOpen(Customer customer) {
        if (customer.getStatus() == CustomerStatus.CLOSED) {
            throw LendingRefusal.customerClosed(customer.getCustomerRef() + "'s account is closed. A closed "
                    + "account cannot apply for a loan.");
        }
    }

    /** One open application per customer per product. */
    public void requireNoDuplicate(Customer customer, Product product) {
        applicationRepository.findFirstByCustomerIdAndProductAndStageIn(customer.getId(), product,
                        ApplicationStage.OPEN)
                .ifPresent(existing -> {
                    throw LendingRefusal.duplicate(customer.getCustomerRef() + " already has an open "
                            + product.label().toLowerCase() + " application, " + existing.getApplicationRef() + ".");
                });
    }
}
