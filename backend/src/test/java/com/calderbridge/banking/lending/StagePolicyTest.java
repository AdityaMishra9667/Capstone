package com.calderbridge.banking.lending;

import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.service.StagePolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static com.calderbridge.banking.lending.domain.ApplicationStage.APPROVED;
import static com.calderbridge.banking.lending.domain.ApplicationStage.DECLINED;
import static com.calderbridge.banking.lending.domain.ApplicationStage.DISBURSED;
import static com.calderbridge.banking.lending.domain.ApplicationStage.SCREENING;
import static com.calderbridge.banking.lending.domain.ApplicationStage.SUBMITTED;
import static com.calderbridge.banking.lending.domain.ApplicationStage.UNDERWRITING;
import static com.calderbridge.banking.lending.domain.ApplicationStage.WITHDRAWN;
import static org.assertj.core.api.Assertions.assertThat;

/** The workflow on its own: every move that is allowed, and that every other move is not. */
class StagePolicyTest {

    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @CsvSource({
            "SUBMITTED, SCREENING", "SUBMITTED, WITHDRAWN",
            "SCREENING, UNDERWRITING", "SCREENING, SUBMITTED", "SCREENING, DECLINED", "SCREENING, WITHDRAWN",
            "UNDERWRITING, APPROVED", "UNDERWRITING, SCREENING", "UNDERWRITING, DECLINED", "UNDERWRITING, WITHDRAWN",
            "APPROVED, DISBURSED", "APPROVED, UNDERWRITING", "APPROVED, WITHDRAWN"
    })
    void theseMovesAreAllowed(ApplicationStage from, ApplicationStage to) {
        assertThat(StagePolicy.isAllowed(from, to)).isTrue();
    }

    @Test
    void everyOtherMoveIsRefused_includingSkippingAndStandingStill() {
        int allowed = 0;
        for (ApplicationStage from : ApplicationStage.values()) {
            for (ApplicationStage to : ApplicationStage.values()) {
                if (StagePolicy.isAllowed(from, to)) {
                    allowed++;
                }
            }
            assertThat(StagePolicy.isAllowed(from, from)).as("%s to itself", from).isFalse();
        }
        assertThat(allowed).isEqualTo(13);
        assertThat(StagePolicy.isAllowed(SUBMITTED, UNDERWRITING)).isFalse();
        assertThat(StagePolicy.isAllowed(SCREENING, APPROVED)).isFalse();
        assertThat(StagePolicy.isAllowed(UNDERWRITING, DISBURSED)).isFalse();
        assertThat(StagePolicy.isAllowed(UNDERWRITING, SUBMITTED)).isFalse();
        assertThat(StagePolicy.isAllowed(SUBMITTED, DECLINED)).isFalse();
        assertThat(StagePolicy.isAllowed(APPROVED, DECLINED)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStage.class, names = {"DISBURSED", "DECLINED", "WITHDRAWN"})
    void finalStages_goNowhere(ApplicationStage stage) {
        assertThat(stage.isFinal()).isTrue();
        assertThat(StagePolicy.allowedFrom(stage)).isEmpty();
    }

    @Test
    void decliningWithdrawingAndGoingBack_needAReason_goingForwardDoesNot() {
        assertThat(StagePolicy.needsReason(SCREENING, DECLINED)).isTrue();
        assertThat(StagePolicy.needsReason(SUBMITTED, WITHDRAWN)).isTrue();
        assertThat(StagePolicy.needsReason(UNDERWRITING, SCREENING)).isTrue();
        assertThat(StagePolicy.needsReason(APPROVED, UNDERWRITING)).isTrue();
        assertThat(StagePolicy.needsReason(SUBMITTED, SCREENING)).isFalse();
        assertThat(StagePolicy.needsReason(UNDERWRITING, APPROVED)).isFalse();
        assertThat(StagePolicy.needsReason(APPROVED, DISBURSED)).isFalse();
    }

    @Test
    void aCustomerMayWithdraw_untilTheLoanIsApproved() {
        assertThat(StagePolicy.customerMayWithdraw(SUBMITTED)).isTrue();
        assertThat(StagePolicy.customerMayWithdraw(SCREENING)).isTrue();
        assertThat(StagePolicy.customerMayWithdraw(UNDERWRITING)).isTrue();
        assertThat(StagePolicy.customerMayWithdraw(APPROVED)).isFalse();
        assertThat(StagePolicy.customerMayWithdraw(DISBURSED)).isFalse();
        assertThat(StagePolicy.customerMayWithdraw(WITHDRAWN)).isFalse();
    }

    @Test
    void inFlight_isTheFourOpenStages() {
        assertThat(ApplicationStage.OPEN).containsExactlyInAnyOrder(SUBMITTED, SCREENING, UNDERWRITING, APPROVED);
    }
}
