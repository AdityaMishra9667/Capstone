package com.calderbridge.banking.onboarding.service;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.config.UkTime;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerNote;
import com.calderbridge.banking.onboarding.domain.NoteType;
import com.calderbridge.banking.onboarding.repository.CustomerNoteRepository;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class CustomerNoteService {

    /** A note may be logged a little ahead of the server's clock (a slow PC clock), but no more. */
    private static final Duration FUTURE_TOLERANCE = Duration.ofMinutes(5);

    private final CustomerNoteRepository customerNoteRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final BankAuditLogger auditLogger;
    private final Clock clock;

    public CustomerNoteService(CustomerNoteRepository customerNoteRepository,
                               CustomerRepository customerRepository,
                               CustomerService customerService,
                               BankAuditLogger auditLogger,
                               Clock clock) {
        this.customerNoteRepository = customerNoteRepository;
        this.customerRepository = customerRepository;
        this.customerService = customerService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    /** Everything logged against a customer, newest first. */
    @Transactional(readOnly = true)
    public List<CustomerNote> list(Actor actor, String customerRef) {
        Customer customer = customerService.find(customerRef);
        BranchAccess.requireCanSee(actor, customer);
        List<CustomerNote> notes = customerNoteRepository.findByCustomerIdOrderByOccurredAtDescIdDesc(customer.getId());
        auditLogger.listed("customer_note", notes.size());
        return notes;
    }

    /**
     * Staff log a contact. {@code occurredAt} defaults to now and may not be in the future. The customer's last
     * contact moves forward to it, never back.
     */
    @Transactional
    public CustomerNote log(Actor actor, String customerRef, NoteType type, String subject, String detail,
                            Instant occurredAt) {
        Customer customer = customerService.find(customerRef);
        BranchAccess.requireCanSee(actor, customer);

        Instant now = clock.instant();
        Instant when = occurredAt == null ? now : occurredAt;
        if (when.isAfter(now.plus(FUTURE_TOLERANCE))) {
            throw new FieldValidationException("occurredAt", "A note cannot be dated in the future (it is "
                    + UkTime.formatDateTime(now) + " now).");
        }
        CustomerNote note = customerNoteRepository.save(new CustomerNote(customer, type, subject.trim(),
                detail == null || detail.isBlank() ? null : detail.trim(), when, actor.username(), now));

        if (customer.getLastContactedAt() == null || when.isAfter(customer.getLastContactedAt())) {
            customer.setLastContactedAt(when);
            customerRepository.save(customer);
        }
        auditLogger.created("customer_note", customer.getCustomerRef());
        return note;
    }
}
