package com.calderbridge.banking.lending;

import com.calderbridge.banking.Fixtures;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.StageChange;
import com.calderbridge.banking.lending.repository.StageChangeRepository;
import com.calderbridge.banking.lending.service.ApprovalAuthority;
import com.calderbridge.banking.lending.service.LendingRefusal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

class ApprovalAuthorityTest {

    private final StageChangeRepository history = mock(StageChangeRepository.class);
    private final ApprovalAuthority authority = new ApprovalAuthority(history);
    private LoanApplication application;

    @BeforeEach
    void anApplicationInUnderwriting() {
        application = Fixtures.application("LA-00082", Fixtures.customer(57, "CUST-00057", Fixtures.marsdenGate()),
                ApplicationStage.UNDERWRITING, "60000.00", "joel.hartley");
        given(history.findFirstByApplicationIdAndToStageOrderByChangedAtDescIdDesc(anyLong(), any()))
                .willReturn(Optional.of(new StageChange(application, ApplicationStage.SCREENING,
                        ApplicationStage.UNDERWRITING, null, "eilidh.mackay", Instant.EPOCH)));
    }

    @Test
    void anOfficer_mayApproveUpToFiftyThousandPounds_exactly() {
        assertThatCode(() -> authority.check(Fixtures.lending(), application, new BigDecimal("50000.00")))
                .doesNotThrowAnyException();
    }

    @Test
    void anOfficer_mayNotApproveAPennyMore() {
        assertThatThrownBy(() -> authority.check(Fixtures.lending(), application, new BigDecimal("50000.01")))
                .isInstanceOfSatisfying(LendingRefusal.class, refusal -> {
                    org.assertj.core.api.Assertions.assertThat(refusal.code()).isEqualTo("APPROVAL_LIMIT_EXCEEDED");
                    org.assertj.core.api.Assertions.assertThat(refusal.getMessage()).contains("£50,000.00");
                });
    }

    @Test
    void aCreditManager_hasNoLimit() {
        assertThatCode(() -> authority.check(Fixtures.manager(), application, new BigDecimal("250000.00")))
                .doesNotThrowAnyException();
    }

    @Test
    void nobodyApprovesWhatTheySubmitted_notEvenACreditManager() {
        LoanApplication own = Fixtures.application("LA-00200", application.getCustomer(), ApplicationStage.UNDERWRITING,
                "5000.00", "manager");
        assertThatThrownBy(() -> authority.check(Fixtures.manager(), own, new BigDecimal("5000.00")))
                .isInstanceOfSatisfying(LendingRefusal.class, refusal ->
                        org.assertj.core.api.Assertions.assertThat(refusal.code()).isEqualTo("SELF_APPROVAL"));
    }

    @Test
    void nobodyApprovesWhatTheyMovedIntoUnderwriting() {
        given(history.findFirstByApplicationIdAndToStageOrderByChangedAtDescIdDesc(anyLong(), any()))
                .willReturn(Optional.of(new StageChange(application, ApplicationStage.SCREENING,
                        ApplicationStage.UNDERWRITING, null, "lending", Instant.EPOCH)));
        assertThatThrownBy(() -> authority.check(Fixtures.lending(), application, new BigDecimal("100.00")))
                .isInstanceOfSatisfying(LendingRefusal.class, refusal ->
                        org.assertj.core.api.Assertions.assertThat(refusal.code()).isEqualTo("SELF_APPROVAL"));
    }

    @Test
    void fourEyesIsCheckedBeforeTheLimit() {
        given(history.findFirstByApplicationIdAndToStageOrderByChangedAtDescIdDesc(anyLong(), any()))
                .willReturn(Optional.of(new StageChange(application, ApplicationStage.SCREENING,
                        ApplicationStage.UNDERWRITING, null, "lending", Instant.EPOCH)));
        assertThatThrownBy(() -> authority.check(Fixtures.lending(), application, new BigDecimal("90000.00")))
                .isInstanceOfSatisfying(LendingRefusal.class, refusal ->
                        org.assertj.core.api.Assertions.assertThat(refusal.code()).isEqualTo("SELF_APPROVAL"));
    }
}
