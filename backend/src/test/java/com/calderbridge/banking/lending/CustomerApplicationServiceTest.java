package com.calderbridge.banking.lending;

import com.calderbridge.banking.Fixtures;
import com.calderbridge.banking.auth.MutableClock;
import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.Product;
import com.calderbridge.banking.lending.repository.CreditCheckRepository;
import com.calderbridge.banking.lending.repository.LoanApplicationRepository;
import com.calderbridge.banking.lending.repository.StageChangeRepository;
import com.calderbridge.banking.lending.service.ApplicationRules;
import com.calderbridge.banking.lending.service.ApplicationService;
import com.calderbridge.banking.lending.service.ApprovalAuthority;
import com.calderbridge.banking.lending.service.CreditBureau;
import com.calderbridge.banking.lending.service.CustomerApplicationService;
import com.calderbridge.banking.lending.service.LendingRefusal;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import com.calderbridge.banking.onboarding.service.CustomerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CustomerApplicationServiceTest {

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

    private CustomerApplicationService service;
    private Customer mine;
    private Customer someoneElse;
    private final Actor me = Fixtures.customerActor("customer@gmail.com");

    @BeforeEach
    void setUp() {
        ApplicationService applicationService = new ApplicationService(applications, history, checks, customers,
                customerService, new ApplicationRules(applications), new ApprovalAuthority(history), bureau, audit,
                new MutableClock(Instant.parse("2026-03-02T10:00:00Z")));
        service = new CustomerApplicationService(customerService, applicationService, applications, audit);
        mine = Fixtures.customer(151, "CUST-00151", Fixtures.branch(3, "BR-0003", "Calder Vale"));
        someoneElse = Fixtures.customer(10, "CUST-00010", Fixtures.kingsbridge());
        given(customerService.ownedBy(me)).willReturn(Optional.of(mine));
        given(history.findByApplicationIdOrderByChangedAtAscIdAsc(anyLong())).willReturn(List.of());
        given(checks.findByApplicationIdOrderByCheckedAtDescIdDesc(anyLong())).willReturn(List.of());
    }

    private LoanApplication stored(String ref, Customer customer, ApplicationStage stage) {
        LoanApplication application = Fixtures.application(ref, customer, stage, "8000.00", "customer");
        given(applications.findByApplicationRef(ref)).willReturn(Optional.of(application));
        given(applications.lockByApplicationRef(ref)).willReturn(Optional.of(application));
        return application;
    }

    @Test
    void someoneElsesApplication_isNotFound_exactlyLikeOneThatDoesNotExist() {
        stored("LA-00084", someoneElse, ApplicationStage.SUBMITTED);
        given(applications.findByApplicationRef("LA-99999")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.mineOne(me, "LA-00084"))
                .isInstanceOfSatisfying(LendingRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo("APPLICATION_NOT_FOUND");
                    assertThat(refusal.getMessage()).isEqualTo("No application with reference LA-00084.");
                });
        assertThatThrownBy(() -> service.mineOne(me, "LA-99999"))
                .isInstanceOfSatisfying(LendingRefusal.class, refusal ->
                        assertThat(refusal.code()).isEqualTo("APPLICATION_NOT_FOUND"));
    }

    @Test
    void aCustomerMayWithdraw_untilApproval() {
        LoanApplication application = stored("LA-00076", mine, ApplicationStage.UNDERWRITING);
        service.withdraw(me, "LA-00076", null);
        assertThat(application.getStage()).isEqualTo(ApplicationStage.WITHDRAWN);

        LoanApplication approved = stored("LA-00090", mine, ApplicationStage.APPROVED);
        assertThatThrownBy(() -> service.withdraw(me, "LA-00090", "Changed my mind"))
                .isInstanceOfSatisfying(LendingRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo("CANNOT_WITHDRAW");
                    assertThat(refusal.getMessage()).contains("call your branch");
                });
        assertThat(approved.getStage()).isEqualTo(ApplicationStage.APPROVED);
    }

    @Test
    void aCustomerWithNoCustomerRecord_seesNoApplications_andCannotApply() {
        Actor stranger = Fixtures.customerActor("new.person@example.com");
        given(customerService.ownedBy(stranger)).willReturn(Optional.empty());
        assertThat(service.mine(stranger)).isEmpty();
        assertThatThrownBy(() -> service.apply(stranger, Product.CAR_LOAN, new BigDecimal("9000.00"), 36, "A car"))
                .isInstanceOfSatisfying(LendingRefusal.class, refusal ->
                        assertThat(refusal.code()).isEqualTo("NO_CUSTOMER_RECORD"));
    }

    @Test
    void anOnlineApplication_isOnTheCustomersOwnRecord() {
        given(applications.saveAndFlush(any())).willAnswer(invocation -> {
            LoanApplication saved = invocation.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(saved, "id", 103L);
            return saved;
        });
        ApplicationService.ApplicationView view = service.apply(me, Product.CAR_LOAN, new BigDecimal("9000.00"), 36,
                "A small van");
        assertThat(view.application().getCustomer()).isSameAs(mine);
        assertThat(view.application().getApplicationRef()).isEqualTo("LA-00103");
        assertThat(view.application().getChannel().name()).isEqualTo("ONLINE");
        assertThat(view.application().getCreatedBy()).isEqualTo("customer");
    }
}
