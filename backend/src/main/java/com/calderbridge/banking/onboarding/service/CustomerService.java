package com.calderbridge.banking.onboarding.service;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.Branch;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import com.calderbridge.banking.onboarding.repository.BranchRepository;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CustomerService {

    public static final int MAX_PAGE_SIZE = 100;

    private static final Sort BY_NAME = Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName"),
            Sort.Order.asc("customerRef"));

    private final CustomerRepository customerRepository;
    private final BranchRepository branchRepository;
    private final BankAuditLogger auditLogger;

    public CustomerService(CustomerRepository customerRepository,
                           BranchRepository branchRepository,
                           BankAuditLogger auditLogger) {
        this.customerRepository = customerRepository;
        this.branchRepository = branchRepository;
        this.auditLogger = auditLogger;
    }

    /**
     * One page of customers, in surname order. A branch user always gets their own branch's customers, whatever
     * they ask for; asking for another branch's is refused.
     */
    @Transactional(readOnly = true)
    public Page<Customer> list(Actor actor, int page, int size, String q, CustomerStatus status, String branchRef) {
        PageRequest pageable = PageRequest.of(checkPage(page), checkSize(size), BY_NAME);
        Page<Customer> found = customerRepository.search(q, status, branchScope(actor, branchRef), pageable);
        auditLogger.listed("customer", found.getNumberOfElements());
        return found;
    }

    @Transactional(readOnly = true)
    public Customer get(Actor actor, String customerRef) {
        Customer customer = find(customerRef);
        BranchAccess.requireCanSee(actor, customer);
        auditLogger.viewed("customer", customer.getCustomerRef());
        return customer;
    }

    /**
     * Staff correct a customer's name and contact details. The status is not edited here: it follows what the
     * customer does (a loan paid out makes them ACTIVE). The version must be the one the caller opened.
     */
    @Transactional
    public Customer update(Actor actor, String customerRef, long version, String firstName, String lastName,
                           String email, String phone) {
        Customer customer = find(customerRef);
        BranchAccess.requireCanSee(actor, customer);
        if (customer.getVersion() != version) {
            throw new CustomerChangedException(customer.getCustomerRef() + " has changed since you opened it. "
                    + "Reload it, then make your change again.");
        }
        customer.setFirstName(firstName.trim());
        customer.setLastName(lastName.trim());
        customer.setEmail(email.trim().toLowerCase());
        customer.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        Customer saved = customerRepository.saveAndFlush(customer);
        auditLogger.updated("customer", customer.getCustomerRef());
        return saved;
    }

    /** The customer record a signed-in customer owns: the oldest one registered under their email, if any. */
    @Transactional(readOnly = true)
    public Optional<Customer> ownedBy(Actor actor) {
        List<Customer> found = customerRepository.findByEmailOrderByIdAsc(actor.email());
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    public Customer find(String customerRef) {
        return customerRepository.findByCustomerRef(customerRef.toUpperCase())
                .orElseThrow(() -> new CustomerNotFoundException(customerRef));
    }

    /** The branch to filter by: a branch user's own, always; for Lending, the one they asked for, if any. */
    public Long branchScope(Actor actor, String branchRef) {
        if (actor.isBranch()) {
            if (branchRef != null && !branchRef.equalsIgnoreCase(actor.branchRef())) {
                throw new NotYourBranchException("You can see only the customers and applications of " + actor.branchRef() + " ("
                        + actor.branchName() + ").");
            }
            return actor.branchId();
        }
        BranchAccess.requireLending(actor, "see every branch");
        if (branchRef == null) {
            return null;
        }
        return branchRepository.findByBranchRef(branchRef.toUpperCase())
                .map(Branch::getId)
                .orElseThrow(() -> new InvalidParameterException("branchRef " + branchRef + " is not a branch"));
    }

    public static int checkPage(int page) {
        if (page < 0) {
            throw new InvalidParameterException("page must be 0 or more");
        }
        return page;
    }

    public static int checkSize(int size) {
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidParameterException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return size;
    }
}
