package com.calderbridge.banking.lending.service;

import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.repository.LoanApplicationRepository;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * The public status lookup: an application reference and the applicant's date of birth. A reference that does not
 * exist and a date of birth that does not match get exactly the same answer, so nobody can find out which
 * references exist.
 */
@Service
public class StatusLookupService {

    private final LoanApplicationRepository applicationRepository;
    private final BankAuditLogger auditLogger;

    public StatusLookupService(LoanApplicationRepository applicationRepository, BankAuditLogger auditLogger) {
        this.applicationRepository = applicationRepository;
        this.auditLogger = auditLogger;
    }

    @Transactional(readOnly = true)
    public LoanApplication lookup(String applicationRef, LocalDate dateOfBirth) {
        LoanApplication application = applicationRepository.findByApplicationRef(applicationRef.trim().toUpperCase())
                .filter(found -> dateOfBirth.equals(found.getCustomer().getDateOfBirth()))
                .orElseThrow(LendingRefusal::noMatch);
        auditLogger.viewed("loan_application_status", application.getApplicationRef());
        return application;
    }
}
