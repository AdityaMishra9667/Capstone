package com.calderbridge.banking.lending.service;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.config.MoneyJson;
import com.calderbridge.banking.config.UkTime;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.Channel;
import com.calderbridge.banking.lending.domain.CreditCheck;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.Product;
import com.calderbridge.banking.lending.domain.StageChange;
import com.calderbridge.banking.lending.repository.CreditCheckRepository;
import com.calderbridge.banking.lending.repository.LoanApplicationRepository;
import com.calderbridge.banking.lending.repository.StageChangeRepository;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import com.calderbridge.banking.onboarding.service.BranchAccess;
import com.calderbridge.banking.onboarding.service.CustomerService;
import com.calderbridge.banking.onboarding.service.FieldValidationException;
import com.calderbridge.banking.onboarding.service.LendingOnlyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Loan applications, for the Lending team and branches, and the parts of the workflow the customer's endpoints
 * share. {@code SecurityConfig} decides which roles reach which method; this class decides by the data (which branch,
 * which stage) and enforces the workflow.
 */
@Service
public class ApplicationService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("submittedAt"), Sort.Order.desc("id"));

    private final LoanApplicationRepository applicationRepository;
    private final StageChangeRepository historyRepository;
    private final CreditCheckRepository creditCheckRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final ApplicationRules rules;
    private final ApprovalAuthority approvalAuthority;
    private final CreditBureau creditBureau;
    private final BankAuditLogger auditLogger;
    private final Clock clock;

    public ApplicationService(LoanApplicationRepository applicationRepository, StageChangeRepository historyRepository,
                              CreditCheckRepository creditCheckRepository, CustomerRepository customerRepository,
                              CustomerService customerService, ApplicationRules rules,
                              ApprovalAuthority approvalAuthority, CreditBureau creditBureau,
                              BankAuditLogger auditLogger, Clock clock) {
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.creditCheckRepository = creditCheckRepository;
        this.customerRepository = customerRepository;
        this.customerService = customerService;
        this.rules = rules;
        this.approvalAuthority = approvalAuthority;
        this.creditBureau = creditBureau;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ reading

    /** One page of applications, newest first. A branch user always gets their own branch's. */
    @Transactional(readOnly = true)
    public Page<LoanApplication> list(Actor actor, int page, int size, String q, ApplicationStage stage,
                                      Product product, String branchRef) {
        PageRequest pageable = PageRequest.of(CustomerService.checkPage(page), CustomerService.checkSize(size),
                NEWEST_FIRST);
        Page<LoanApplication> found = applicationRepository.search(q, stage, product,
                customerService.branchScope(actor, branchRef), pageable);
        auditLogger.listed("loan_application", found.getNumberOfElements());
        return found;
    }

    /** Every application one customer has made, newest first. */
    @Transactional(readOnly = true)
    public List<LoanApplication> forCustomer(Actor actor, String customerRef) {
        Customer customer = customerService.find(customerRef);
        BranchAccess.requireCanSee(actor, customer);
        List<LoanApplication> found = applicationRepository.findByCustomerIdOrderBySubmittedAtDescIdDesc(customer.getId());
        auditLogger.listed("loan_application", found.size());
        return found;
    }

    @Transactional(readOnly = true)
    public ApplicationView get(Actor actor, String applicationRef) {
        LoanApplication application = find(applicationRef);
        BranchAccess.requireCanSee(actor, application.getCustomer());
        auditLogger.viewed("loan_application", application.getApplicationRef());
        return view(application);
    }

    /** How much is in flight, by stage and by product, every stage and product listed. Summed by the database. */
    @Transactional(readOnly = true)
    public InFlightSummary inFlight() {
        Map<ApplicationStage, Object[]> stageRows = new EnumMap<>(ApplicationStage.class);
        for (Object[] row : applicationRepository.inFlightByStage(ApplicationStage.OPEN)) {
            stageRows.put((ApplicationStage) row[0], row);
        }
        Map<Product, Object[]> productRows = new EnumMap<>(Product.class);
        for (Object[] row : applicationRepository.inFlightByProduct(ApplicationStage.OPEN)) {
            productRows.put((Product) row[0], row);
        }

        List<InFlightSummary.Line> byStage = new ArrayList<>();
        long count = 0;
        BigDecimal value = zero();
        BigDecimal requested = zero();
        for (ApplicationStage stage : ApplicationStage.FORWARD) {
            if (!stage.isOpen()) {
                continue;
            }
            Object[] row = stageRows.get(stage);
            InFlightSummary.Line line = row == null
                    ? new InFlightSummary.Line(stage, null, 0, zero(), zero())
                    : new InFlightSummary.Line(stage, null, ((Number) row[1]).longValue(), money(row[2]), money(row[3]));
            byStage.add(line);
            count += line.count();
            value = value.add(line.value());
            requested = requested.add(line.requested());
        }
        List<InFlightSummary.Line> byProduct = new ArrayList<>();
        for (Product product : Product.values()) {
            Object[] row = productRows.get(product);
            byProduct.add(row == null
                    ? new InFlightSummary.Line(null, product, 0, zero(), zero())
                    : new InFlightSummary.Line(null, product, ((Number) row[1]).longValue(), money(row[2]),
                    money(row[3])));
        }
        auditLogger.listed("in_flight", byStage.size());
        return new InFlightSummary(clock.instant(), byStage, byProduct,
                new InFlightSummary.Line(null, null, count, value, requested));
    }

    // ------------------------------------------------------------------ changing

    /** The Lending team or a branch take an application for a customer. */
    @Transactional
    public ApplicationView submit(Actor actor, String customerRef, Product product, BigDecimal requestedAmount,
                                  int termMonths, String purpose) {
        Customer customer = customerService.find(customerRef);
        BranchAccess.requireCanSee(actor, customer);
        LoanApplication application = create(actor, customer, product, requestedAmount, termMonths, purpose,
                actor.isBranch() ? Channel.BRANCH : Channel.LENDING);
        return view(application);
    }

    /**
     * The Lending team correct an application: the amount, the term, the purpose and, during underwriting, the agreed
     * amount. Not once it is approved (send it back to underwriting first), and not once it is closed.
     */
    @Transactional
    public ApplicationView edit(Actor actor, String applicationRef, long version, BigDecimal requestedAmount,
                                int termMonths, String purpose, BigDecimal agreedAmount) {
        BranchAccess.requireLending(actor, "correct an application");
        LoanApplication application = lock(applicationRef);
        String ref = application.getApplicationRef();
        if (application.getVersion() != version) {
            throw LendingRefusal.changed(ref + " has changed since you opened it. Reload it, then make your change "
                    + "again.");
        }
        if (application.getStage().isFinal()) {
            throw LendingRefusal.closed(ref + " is " + application.getStage() + ". It can no longer be changed.");
        }
        if (application.getStage() == ApplicationStage.APPROVED) {
            throw LendingRefusal.locked(ref + " is approved, so its amounts are fixed. To change them, move it back "
                    + "to underwriting first.");
        }
        Product product = application.getProduct();
        rules.checkAmount(product, requestedAmount);
        rules.checkTerm(product, termMonths);
        if (agreedAmount != null && application.getStage() != ApplicationStage.UNDERWRITING) {
            throw new FieldValidationException("agreedAmount", "The agreed amount is set during underwriting.");
        }
        BigDecimal agreed = application.getStage() == ApplicationStage.UNDERWRITING ? agreedAmount : null;
        rules.checkAgreed(agreed, requestedAmount);

        application.setRequestedAmount(requestedAmount);
        application.setTermMonths(termMonths);
        application.setPurpose(purpose.trim());
        application.setAgreedAmount(agreed);
        application.setUpdatedAt(clock.instant());
        applicationRepository.saveAndFlush(application);
        auditLogger.updated("loan_application", ref);
        return view(application);
    }

    /** Lending move an application on (or back); a branch may only withdraw one. */
    @Transactional
    public ApplicationView move(Actor actor, String applicationRef, ApplicationStage fromStage,
                                ApplicationStage toStage, String reason, BigDecimal agreedAmount) {
        LoanApplication application = lock(applicationRef);
        BranchAccess.requireCanSee(actor, application.getCustomer());
        applyMove(actor, application, fromStage, toStage, reason, agreedAmount);
        applicationRepository.saveAndFlush(application);
        return view(application);
    }

    /**
     * Run a credit check. Only at screening, and only for a customer with a National Insurance number. If the bureau
     * does not answer, nothing is recorded and nothing moves: the application waits at screening. Every completed
     * check is kept, and each one is a search on the customer's credit file, so a check is not something to repeat
     * by accident.
     */
    @Transactional
    public ApplicationView creditCheck(Actor actor, String applicationRef) {
        BranchAccess.requireLending(actor, "run a credit check");
        LoanApplication application = find(applicationRef);
        String ref = application.getApplicationRef();
        if (application.getStage() != ApplicationStage.SCREENING) {
            throw LendingRefusal.creditCheckNotAllowed("A credit check is run at screening. " + ref + " is "
                    + application.getStage() + ".");
        }
        Customer customer = application.getCustomer();
        String ni = customer.getNationalInsuranceNumber();
        if (ni == null || ni.isBlank()) {
            throw LendingRefusal.noNationalInsuranceNumber(customer.getCustomerRef() + " has no National Insurance "
                    + "number on file, so the bureau cannot be asked.");
        }
        CreditBureau.BureauReport report;
        try {
            report = creditBureau.check(ni);
        } catch (CreditBureau.BureauUnavailableException ex) {
            auditLogger.creditChecked(ref, "UNAVAILABLE", actor.username());
            throw LendingRefusal.bureauUnavailable();
        }
        creditCheckRepository.saveAndFlush(new CreditCheck(application, report.score(), report.reference(),
                actor.username(), clock.instant()));
        auditLogger.creditChecked(ref, "COMPLETED", actor.username());
        return view(application);
    }

    // ------------------------------------------------------------------ shared with the customer's endpoints

    LoanApplication create(Actor actor, Customer customer, Product product, BigDecimal requestedAmount,
                           int termMonths, String purpose, Channel channel) {
        rules.requireCustomerOpen(customer);
        rules.checkAmount(product, requestedAmount);
        rules.checkTerm(product, termMonths);
        rules.requireNoDuplicate(customer, product);

        Instant now = clock.instant();
        String provisional = "NEW-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        LoanApplication application = new LoanApplication(provisional, customer, product, requestedAmount,
                termMonths, purpose.trim(), channel, actor.username(), now);
        applicationRepository.saveAndFlush(application);
        application.setApplicationRef(String.format("LA-%05d", application.getId()));
        applicationRepository.saveAndFlush(application);
        historyRepository.save(new StageChange(application, null, ApplicationStage.SUBMITTED, null,
                actor.username(), now));
        auditLogger.created("loan_application", application.getApplicationRef());
        return application;
    }

    /**
     * The workflow, in the order the checks are made: the stage the caller saw must still be the stage
     * (STALE_STAGE); a final application does not move (APPLICATION_CLOSED); only Lending move an application anywhere
     * but WITHDRAWN (LENDING_ONLY); the move must be one the workflow allows (INVALID_STAGE_MOVE); then what the move
     * needs: a reason, a credit check, an agreed amount, and the authority to approve it.
     */
    void applyMove(Actor actor, LoanApplication application, ApplicationStage fromStage, ApplicationStage toStage,
                   String reason, BigDecimal agreedAmount) {
        String ref = application.getApplicationRef();
        ApplicationStage current = application.getStage();
        if (fromStage != current) {
            auditLogger.refused("move", ref, "STALE_STAGE", actor.username());
            throw LendingRefusal.staleStage(ref + " is " + current + " now, not " + fromStage
                    + ": someone else has moved it. Reload it to see what changed.");
        }
        if (current.isFinal()) {
            throw LendingRefusal.closed(ref + " is " + current + ". Nothing more can be done to it.");
        }
        if (!actor.isLending() && toStage != ApplicationStage.WITHDRAWN) {
            throw new LendingOnlyException("Only the Lending team can move an application to " + toStage
                    + ". You can withdraw it.");
        }
        if (!StagePolicy.isAllowed(current, toStage)) {
            throw LendingRefusal.invalidMove("An application cannot go from " + current + " to " + toStage + ".");
        }
        String why = reason == null || reason.isBlank() ? null : reason.trim();
        if (StagePolicy.needsReason(current, toStage) && why == null) {
            throw new FieldValidationException("reason", "Give a reason.");
        }
        if (toStage != ApplicationStage.APPROVED && agreedAmount != null) {
            throw new FieldValidationException("agreedAmount", "Only an approval takes an agreed amount.");
        }
        if (toStage == ApplicationStage.UNDERWRITING && !creditCheckRepository.existsByApplicationId(application.getId())) {
            throw LendingRefusal.creditCheckRequired("Run a credit check on " + ref
                    + " before it goes to underwriting.");
        }
        if (toStage == ApplicationStage.APPROVED) {
            BigDecimal agreed = agreedAmount != null ? agreedAmount : application.getAgreedAmount();
            if (agreed == null) {
                throw new FieldValidationException("agreedAmount", "Enter the amount agreed.");
            }
            rules.checkAgreed(agreed, application.getRequestedAmount());
            approvalAuthority.check(actor, application, agreed);
            application.setAgreedAmount(agreed);
        }

        Instant now = clock.instant();
        application.setStage(toStage);
        application.setUpdatedAt(now);
        if (toStage == ApplicationStage.DISBURSED) {
            application.setDisbursedOn(UkTime.today(clock));
            activate(application.getCustomer());
        }
        historyRepository.save(new StageChange(application, current, toStage, why, actor.username(), now));
        auditLogger.stageChanged(ref, current.name(), toStage.name(), actor.username());
    }

    ApplicationView view(LoanApplication application) {
        return new ApplicationView(application,
                historyRepository.findByApplicationIdOrderByChangedAtAscIdAsc(application.getId()),
                creditCheckRepository.findByApplicationIdOrderByCheckedAtDescIdDesc(application.getId()));
    }

    LoanApplication find(String applicationRef) {
        return applicationRepository.findByApplicationRef(applicationRef.toUpperCase())
                .orElseThrow(() -> LendingRefusal.notFound(applicationRef));
    }

    LoanApplication lock(String applicationRef) {
        return applicationRepository.lockByApplicationRef(applicationRef.toUpperCase())
                .orElseThrow(() -> LendingRefusal.notFound(applicationRef));
    }

    /** A loan paid out makes the customer an active customer, if they were not already. A closed account stays closed. */
    private void activate(Customer customer) {
        if (customer.getStatus() == CustomerStatus.ONBOARDING || customer.getStatus() == CustomerStatus.DORMANT) {
            customer.setStatus(CustomerStatus.ACTIVE);
            customerRepository.save(customer);
            auditLogger.updated("customer", customer.getCustomerRef());
        }
    }

    static BigDecimal money(Object value) {
        BigDecimal amount = value instanceof BigDecimal decimal ? decimal : new BigDecimal(String.valueOf(value));
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }

    /** "£12,500.00" for messages. */
    static String pounds(BigDecimal amount) {
        return MoneyJson.pounds(amount);
    }

    /** An application with its stage history (oldest first) and its credit checks (newest first). */
    public record ApplicationView(LoanApplication application, List<StageChange> history,
                                  List<CreditCheck> creditChecks) {
    }
}
