package com.calderbridge.banking.lending.service;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.Channel;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.Product;
import com.calderbridge.banking.lending.repository.LoanApplicationRepository;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.service.CustomerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * A signed-in customer's own applications. Their customer record is the one registered under their account's email;
 * an application on any other record is not found, exactly like one that does not exist.
 */
@Service
public class CustomerApplicationService {

    private final CustomerService customerService;
    private final ApplicationService applicationService;
    private final LoanApplicationRepository applicationRepository;
    private final BankAuditLogger auditLogger;

    public CustomerApplicationService(CustomerService customerService, ApplicationService applicationService,
                                      LoanApplicationRepository applicationRepository, BankAuditLogger auditLogger) {
        this.customerService = customerService;
        this.applicationService = applicationService;
        this.applicationRepository = applicationRepository;
        this.auditLogger = auditLogger;
    }

    @Transactional(readOnly = true)
    public Customer profile(Actor actor) {
        return customerService.ownedBy(actor).orElseThrow(LendingRefusal::noCustomerRecord);
    }

    /** Newest first. Empty when the customer has no customer record yet. */
    @Transactional(readOnly = true)
    public List<LoanApplication> mine(Actor actor) {
        List<LoanApplication> found = customerService.ownedBy(actor)
                .map(customer -> applicationRepository.findByCustomerIdOrderBySubmittedAtDescIdDesc(customer.getId()))
                .orElse(List.of());
        auditLogger.listed("loan_application", found.size());
        return found;
    }

    @Transactional(readOnly = true)
    public ApplicationService.ApplicationView mineOne(Actor actor, String applicationRef) {
        LoanApplication application = owned(actor, applicationService.find(applicationRef), applicationRef);
        auditLogger.viewed("loan_application", application.getApplicationRef());
        return applicationService.view(application);
    }

    @Transactional
    public ApplicationService.ApplicationView apply(Actor actor, Product product, BigDecimal requestedAmount,
                                                    int termMonths, String purpose) {
        Customer customer = profile(actor);
        LoanApplication application = applicationService.create(actor, customer, product, requestedAmount,
                termMonths, purpose, Channel.ONLINE);
        return applicationService.view(application);
    }

    /**
     * A customer withdraws their own application, until it is approved. They are shown a coarser status than staff,
     * so they cannot say which stage they saw; the row lock still takes two requests one after the other.
     */
    @Transactional
    public ApplicationService.ApplicationView withdraw(Actor actor, String applicationRef, String reason) {
        LoanApplication application = owned(actor, applicationService.lock(applicationRef), applicationRef);
        ApplicationStage stage = application.getStage();
        if (!StagePolicy.customerMayWithdraw(stage)) {
            throw LendingRefusal.cannotWithdraw(stage == ApplicationStage.APPROVED
                    ? "Your loan has been approved, so it can no longer be withdrawn online. Please call your branch."
                    : "This application is closed and cannot be withdrawn.");
        }
        String why = reason == null || reason.isBlank() ? "Withdrawn by the customer online." : reason.trim();
        applicationService.applyMove(actor, application, stage, ApplicationStage.WITHDRAWN, why, null);
        applicationRepository.saveAndFlush(application);
        return applicationService.view(application);
    }

    private LoanApplication owned(Actor actor, LoanApplication application, String applicationRef) {
        Customer mine = customerService.ownedBy(actor).orElse(null);
        if (mine == null || !mine.getId().equals(application.getCustomer().getId())) {
            throw LendingRefusal.notFound(applicationRef);
        }
        return application;
    }
}
