package com.calderbridge.banking.lending;

import com.calderbridge.banking.Fixtures;
import com.calderbridge.banking.auth.MutableClock;
import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.CreditCheck;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.Product;
import com.calderbridge.banking.lending.domain.StageChange;
import com.calderbridge.banking.lending.repository.CreditCheckRepository;
import com.calderbridge.banking.lending.repository.LoanApplicationRepository;
import com.calderbridge.banking.lending.repository.StageChangeRepository;
import com.calderbridge.banking.lending.service.ApplicationRules;
import com.calderbridge.banking.lending.service.ApplicationService;
import com.calderbridge.banking.lending.service.ApprovalAuthority;
import com.calderbridge.banking.lending.service.CreditBureau;
import com.calderbridge.banking.lending.service.LendingRefusal;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import com.calderbridge.banking.onboarding.service.CustomerService;
import com.calderbridge.banking.onboarding.service.FieldValidationException;
import com.calderbridge.banking.onboarding.service.LendingOnlyException;
import com.calderbridge.banking.onboarding.service.NotYourBranchException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApplicationServiceTest {

    @Mock
    private LoanApplicationRepository applications;
    @Mock
    private StageChangeRepository history;
    @Mock
    private CreditCheckRepository checks;
    @Mock
    private CustomerRepository customers;
    @Mock
    private CustomerService customerService;
    @Mock
    private CreditBureau bureau;
    @Mock
    private BankAuditLogger audit;

    private final MutableClock clock = new MutableClock(Instant.parse("2026-03-02T10:00:00Z"));
    private ApplicationService service;
    private Customer customer;

    @BeforeEach
    void setUp() {
        service = new ApplicationService(applications, history, checks, customers, customerService,
                new ApplicationRules(applications), new ApprovalAuthority(history), bureau, audit, clock);
        customer = Fixtures.customer(10, "CUST-00010", Fixtures.kingsbridge());
        given(customerService.find(anyString())).willReturn(customer);
        given(history.findByApplicationIdOrderByChangedAtAscIdAsc(anyLong())).willReturn(List.of());
        given(checks.findByApplicationIdOrderByCheckedAtDescIdDesc(anyLong())).willReturn(List.of());
        given(history.findFirstByApplicationIdAndToStageOrderByChangedAtDescIdDesc(anyLong(), any()))
                .willReturn(Optional.empty());
    }

    private LoanApplication at(ApplicationStage stage, String amount) {
        LoanApplication application = Fixtures.application("LA-00084", customer, stage, amount, "branch");
        given(applications.lockByApplicationRef("LA-00084")).willReturn(Optional.of(application));
        given(applications.findByApplicationRef("LA-00084")).willReturn(Optional.of(application));
        return application;
    }

    private ApplicationService.ApplicationView move(Actor actor, ApplicationStage from, ApplicationStage to,
                                                    String reason, String agreed) {
        return service.move(actor, "LA-00084", from, to, reason, agreed == null ? null : new BigDecimal(agreed));
    }

    private static String code(Throwable thrown) {
        return ((LendingRefusal) thrown).code();
    }

    // ------------------------------------------------------------------ moves

    @Test
    void aMoveFromAStageThatHasChanged_isStale_andChangesNothing() {
        LoanApplication application = at(ApplicationStage.SCREENING, "5000.00");
        assertThatThrownBy(() -> move(Fixtures.lending(), ApplicationStage.SUBMITTED, ApplicationStage.SCREENING, null, null))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("STALE_STAGE"));
        assertThat(application.getStage()).isEqualTo(ApplicationStage.SCREENING);
        verify(history, never()).save(any());
    }

    @Test
    void aClosedApplication_doesNotMove() {
        at(ApplicationStage.DECLINED, "5000.00");
        assertThatThrownBy(() -> move(Fixtures.lending(), ApplicationStage.DECLINED, ApplicationStage.SCREENING, "x", null))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("APPLICATION_CLOSED"));
    }

    @Test
    void aBranch_mayOnlyWithdraw() {
        at(ApplicationStage.SUBMITTED, "5000.00");
        Actor branch = Fixtures.branchUser(Fixtures.kingsbridge());
        assertThatThrownBy(() -> move(branch, ApplicationStage.SUBMITTED, ApplicationStage.SCREENING, null, null))
                .isInstanceOf(LendingOnlyException.class);
        move(branch, ApplicationStage.SUBMITTED, ApplicationStage.WITHDRAWN, "Customer no longer needs it.", null);
    }

    @Test
    void anotherBranchsApplication_isNotYours() {
        LoanApplication application = at(ApplicationStage.SUBMITTED, "5000.00");
        Actor marsden = Fixtures.branchUser(Fixtures.marsdenGate());
        assertThatThrownBy(() -> move(marsden, ApplicationStage.SUBMITTED, ApplicationStage.WITHDRAWN, "x", null))
                .isInstanceOf(NotYourBranchException.class);
        assertThat(application.getStage()).isEqualTo(ApplicationStage.SUBMITTED);
    }

    @Test
    void skippingAStage_isInvalid() {
        at(ApplicationStage.SUBMITTED, "5000.00");
        assertThatThrownBy(() -> move(Fixtures.lending(), ApplicationStage.SUBMITTED, ApplicationStage.UNDERWRITING, null, null))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("INVALID_STAGE_MOVE"));
    }

    @Test
    void decliningWithoutAReason_isAValidationFailure() {
        at(ApplicationStage.SCREENING, "5000.00");
        assertThatThrownBy(() -> move(Fixtures.lending(), ApplicationStage.SCREENING, ApplicationStage.DECLINED, "  ", null))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        ex -> assertThat(ex.getFields()).containsKey("reason"));
    }

    @Test
    void underwritingNeedsACreditCheck() {
        at(ApplicationStage.SCREENING, "5000.00");
        given(checks.existsByApplicationId(anyLong())).willReturn(false);
        assertThatThrownBy(() -> move(Fixtures.lending(), ApplicationStage.SCREENING, ApplicationStage.UNDERWRITING, null, null))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("CREDIT_CHECK_REQUIRED"));

        given(checks.existsByApplicationId(anyLong())).willReturn(true);
        ApplicationService.ApplicationView view = move(Fixtures.lending(), ApplicationStage.SCREENING,
                ApplicationStage.UNDERWRITING, null, null);
        assertThat(view.application().getStage()).isEqualTo(ApplicationStage.UNDERWRITING);
    }

    @Test
    void approvingNeedsAnAgreedAmount_noMoreThanWasRequested() {
        at(ApplicationStage.UNDERWRITING, "5000.00");
        assertThatThrownBy(() -> move(Fixtures.lending(), ApplicationStage.UNDERWRITING, ApplicationStage.APPROVED, null, null))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        ex -> assertThat(ex.getFields()).containsKey("agreedAmount"));
        assertThatThrownBy(() -> move(Fixtures.lending(), ApplicationStage.UNDERWRITING, ApplicationStage.APPROVED, null, "5000.01"))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        ex -> assertThat(ex.getFields().get("agreedAmount")).contains("£5,000.00"));

        ApplicationService.ApplicationView view = move(Fixtures.lending(), ApplicationStage.UNDERWRITING,
                ApplicationStage.APPROVED, null, "4500.00");
        assertThat(view.application().getAgreedAmount()).isEqualByComparingTo("4500.00");
    }

    @Test
    void onlyAnApproval_takesAnAgreedAmount() {
        at(ApplicationStage.SCREENING, "5000.00");
        given(checks.existsByApplicationId(anyLong())).willReturn(true);
        assertThatThrownBy(() -> move(Fixtures.lending(), ApplicationStage.SCREENING, ApplicationStage.UNDERWRITING, null, "4000.00"))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        ex -> assertThat(ex.getFields()).containsKey("agreedAmount"));
    }

    @Test
    void approvingIsRefused_forWhoeverSubmittedIt() {
        LoanApplication application = at(ApplicationStage.UNDERWRITING, "5000.00");
        Actor submitter = new Actor("branch", "x", "x", com.calderbridge.banking.auth.domain.UserRole.LENDING,
                null, null, null, true);
        assertThatThrownBy(() -> move(submitter, ApplicationStage.UNDERWRITING, ApplicationStage.APPROVED, null, "5000.00"))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("SELF_APPROVAL"));
        assertThat(application.getStage()).isEqualTo(ApplicationStage.UNDERWRITING);
        assertThat(application.getAgreedAmount()).isNull();
    }

    @Test
    void payingOut_recordsTheUkDay_andMakesTheCustomerActive() {
        LoanApplication application = at(ApplicationStage.APPROVED, "5000.00");
        application.setAgreedAmount(new BigDecimal("5000.00"));
        customer.setStatus(CustomerStatus.DORMANT);
        // 23:40 UTC on 30 June is 00:40 BST on 1 July: the loan was paid out on 1 July.
        clock.setNow(Instant.parse("2026-06-30T23:40:00Z"));

        move(Fixtures.lending(), ApplicationStage.APPROVED, ApplicationStage.DISBURSED, null, null);

        assertThat(application.getDisbursedOn()).isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
        verify(customers).save(customer);
    }

    @Test
    void payingOut_leavesAClosedAccountClosed() {
        LoanApplication application = at(ApplicationStage.APPROVED, "5000.00");
        application.setAgreedAmount(new BigDecimal("5000.00"));
        customer.setStatus(CustomerStatus.CLOSED);
        move(Fixtures.lending(), ApplicationStage.APPROVED, ApplicationStage.DISBURSED, null, null);
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.CLOSED);
    }

    @Test
    void everyMove_isWrittenToTheHistory_withWhoAndWhy() {
        at(ApplicationStage.UNDERWRITING, "5000.00");
        move(Fixtures.lending(), ApplicationStage.UNDERWRITING, ApplicationStage.SCREENING, "  Need payslips.  ", null);
        verify(history).save(org.mockito.ArgumentMatchers.argThat((StageChange change) ->
                change.getFromStage() == ApplicationStage.UNDERWRITING
                        && change.getToStage() == ApplicationStage.SCREENING
                        && change.getReason().equals("Need payslips.")
                        && change.getChangedBy().equals("lending")
                        && change.getChangedAt().equals(clock.instant())));
    }

    // ------------------------------------------------------------------ creating

    @Test
    void aClosedAccount_cannotApply() {
        customer.setStatus(CustomerStatus.CLOSED);
        assertThatThrownBy(() -> service.submit(Fixtures.lending(), "CUST-00010", Product.PERSONAL_LOAN,
                new BigDecimal("5000.00"), 36, "Car repairs"))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("CUSTOMER_CLOSED"));
    }

    @Test
    void oneOpenApplicationPerProduct() {
        LoanApplication open = Fixtures.application("LA-00084", customer, ApplicationStage.SCREENING, "5000.00", "branch");
        given(applications.findFirstByCustomerIdAndProductAndStageIn(anyLong(), any(), any())).willReturn(Optional.of(open));
        assertThatThrownBy(() -> service.submit(Fixtures.lending(), "CUST-00010", Product.PERSONAL_LOAN,
                new BigDecimal("5000.00"), 36, "Car repairs"))
                .satisfies(thrown -> {
                    assertThat(code(thrown)).isEqualTo("DUPLICATE_APPLICATION");
                    assertThat(thrown.getMessage()).contains("LA-00084");
                });
    }

    @Test
    void theAmountAndTerm_mustBeWithinTheProductsLimits() {
        assertThatThrownBy(() -> service.submit(Fixtures.lending(), "CUST-00010", Product.PERSONAL_LOAN,
                new BigDecimal("25000.01"), 36, "x"))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        ex -> assertThat(ex.getFields().get("requestedAmount")).contains("£1,000.00").contains("£25,000.00"));
        assertThatThrownBy(() -> service.submit(Fixtures.lending(), "CUST-00010", Product.CAR_LOAN,
                new BigDecimal("5000.00"), 61, "x"))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        ex -> assertThat(ex.getFields()).containsKey("termMonths"));
    }

    // ------------------------------------------------------------------ editing

    @Test
    void anEditFromAnOlderVersion_isRefused() {
        at(ApplicationStage.SCREENING, "5000.00");
        assertThatThrownBy(() -> service.edit(Fixtures.lending(), "LA-00084", 7, new BigDecimal("6000.00"), 36, "x", null))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("APPLICATION_CHANGED"));
    }

    @Test
    void anApprovedApplication_isLocked_andAClosedOneIsClosed() {
        at(ApplicationStage.APPROVED, "5000.00");
        assertThatThrownBy(() -> service.edit(Fixtures.lending(), "LA-00084", 0, new BigDecimal("6000.00"), 36, "x", null))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("APPLICATION_LOCKED"));
        at(ApplicationStage.WITHDRAWN, "5000.00");
        assertThatThrownBy(() -> service.edit(Fixtures.lending(), "LA-00084", 0, new BigDecimal("6000.00"), 36, "x", null))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("APPLICATION_CLOSED"));
    }

    @Test
    void theAgreedAmount_isSetOnlyDuringUnderwriting() {
        at(ApplicationStage.SCREENING, "5000.00");
        assertThatThrownBy(() -> service.edit(Fixtures.lending(), "LA-00084", 0, new BigDecimal("5000.00"), 36, "x",
                new BigDecimal("4000.00")))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        ex -> assertThat(ex.getFields()).containsKey("agreedAmount"));

        LoanApplication application = at(ApplicationStage.UNDERWRITING, "5000.00");
        service.edit(Fixtures.lending(), "LA-00084", 0, new BigDecimal("5000.00"), 36, "x", new BigDecimal("4000.00"));
        assertThat(application.getAgreedAmount()).isEqualByComparingTo("4000.00");
    }

    @Test
    void onlyLending_editAnApplication() {
        at(ApplicationStage.SCREENING, "5000.00");
        assertThatThrownBy(() -> service.edit(Fixtures.branchUser(Fixtures.kingsbridge()), "LA-00084", 0,
                new BigDecimal("5000.00"), 36, "x", null))
                .isInstanceOf(LendingOnlyException.class);
    }

    // ------------------------------------------------------------------ the credit check

    @Test
    void aCreditCheck_isRunOnlyAtScreening() {
        at(ApplicationStage.SUBMITTED, "5000.00");
        assertThatThrownBy(() -> service.creditCheck(Fixtures.lending(), "LA-00084"))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("CREDIT_CHECK_NOT_ALLOWED"));
        verifyNoInteractions(bureau);
    }

    @Test
    void aCustomerWithNoNationalInsuranceNumber_cannotBeChecked() {
        at(ApplicationStage.SCREENING, "5000.00");
        customer.setNationalInsuranceNumber(null);
        assertThatThrownBy(() -> service.creditCheck(Fixtures.lending(), "LA-00084"))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("NO_NI_NUMBER"));
        verifyNoInteractions(bureau);
    }

    @Test
    void whenTheBureauDoesNotAnswer_nothingIsRecorded_andNothingMoves() {
        LoanApplication application = at(ApplicationStage.SCREENING, "5000.00");
        given(bureau.check(anyString())).willThrow(new CreditBureau.BureauUnavailableException("timeout"));
        assertThatThrownBy(() -> service.creditCheck(Fixtures.lending(), "LA-00084"))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("BUREAU_UNAVAILABLE"));
        verify(checks, never()).saveAndFlush(any());
        assertThat(application.getStage()).isEqualTo(ApplicationStage.SCREENING);
    }

    @Test
    void aCompletedCheck_isKept_withItsBand() {
        at(ApplicationStage.SCREENING, "5000.00");
        given(bureau.check("WZ171271B")).willReturn(new CreditBureau.BureauReport(316, "NGC-1"));
        service.creditCheck(Fixtures.lending(), "LA-00084");
        verify(checks).saveAndFlush(org.mockito.ArgumentMatchers.argThat((CreditCheck check) ->
                check.getScore() == 316 && check.getBand().name().equals("POOR")
                        && check.getCheckedBy().equals("lending")));
    }

    @Test
    void anUnknownReference_isNotFound() {
        given(applications.findByApplicationRef(anyString())).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(Fixtures.lending(), "LA-99999"))
                .satisfies(thrown -> assertThat(code(thrown)).isEqualTo("APPLICATION_NOT_FOUND"));
    }
}
