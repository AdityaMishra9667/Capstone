package com.calderbridge.banking.lending.service;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.config.MoneyJson;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.repository.StageChangeRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Who may approve what. Two rules, both from the bank's credit policy, both enforced here and nowhere else:
 *
 * <ul>
 *   <li><b>Four eyes.</b> Nobody approves an application they submitted, or one they moved into underwriting
 *       (the most recent move there counts). Refused with SELF_APPROVAL.</li>
 *   <li><b>Limits.</b> A lending officer may approve up to {@link #OFFICER_LIMIT} agreed; above that it takes a
 *       credit manager. Refused with APPROVAL_LIMIT_EXCEEDED.</li>
 * </ul>
 */
@Component
public class ApprovalAuthority {

    /** The most a lending officer may approve, inclusive. */
    public static final BigDecimal OFFICER_LIMIT = new BigDecimal("50000.00");

    private final StageChangeRepository historyRepository;

    public ApprovalAuthority(StageChangeRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    public void check(Actor actor, LoanApplication application, BigDecimal agreedAmount) {
        String ref = application.getApplicationRef();
        if (actor.username().equals(application.getCreatedBy())) {
            throw LendingRefusal.selfApproval("You submitted " + ref + ", so someone else must approve it.");
        }
        historyRepository.findFirstByApplicationIdAndToStageOrderByChangedAtDescIdDesc(application.getId(),
                        ApplicationStage.UNDERWRITING)
                .filter(change -> change.getChangedBy().equals(actor.username()))
                .ifPresent(change -> {
                    throw LendingRefusal.selfApproval("You moved " + ref + " into underwriting, so someone else "
                            + "must approve it.");
                });
        if (!actor.creditManager() && agreedAmount.compareTo(OFFICER_LIMIT) > 0) {
            throw LendingRefusal.approvalLimitExceeded("Approving " + MoneyJson.pounds(agreedAmount)
                    + " needs a credit manager. A lending officer may approve up to "
                    + MoneyJson.pounds(OFFICER_LIMIT) + ".");
        }
    }
}
