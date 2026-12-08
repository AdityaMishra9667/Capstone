package com.calderbridge.banking.lending.service;

import com.calderbridge.banking.lending.domain.ApplicationStage;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.calderbridge.banking.lending.domain.ApplicationStage.APPROVED;
import static com.calderbridge.banking.lending.domain.ApplicationStage.DECLINED;
import static com.calderbridge.banking.lending.domain.ApplicationStage.DISBURSED;
import static com.calderbridge.banking.lending.domain.ApplicationStage.SCREENING;
import static com.calderbridge.banking.lending.domain.ApplicationStage.SUBMITTED;
import static com.calderbridge.banking.lending.domain.ApplicationStage.UNDERWRITING;
import static com.calderbridge.banking.lending.domain.ApplicationStage.WITHDRAWN;

/**
 * Which stage moves are allowed. No database, no clock: just the rules.
 *
 * <ul>
 *   <li>Forward one step at a time: SUBMITTED, SCREENING, UNDERWRITING, APPROVED, DISBURSED. Never skipping.</li>
 *   <li>Back one step from SCREENING, UNDERWRITING or APPROVED, with a reason.</li>
 *   <li>DECLINED from SCREENING or UNDERWRITING, with a reason: a decision needs an assessment.</li>
 *   <li>WITHDRAWN from any open stage, with a reason.</li>
 *   <li>DISBURSED, DECLINED and WITHDRAWN are final: nothing moves out of them.</li>
 * </ul>
 *
 * Who may make which move, and what a move needs (a credit check, an agreed amount, the authority to approve), is
 * checked in {@link ApplicationService}.
 */
public final class StagePolicy {

    private static final Map<ApplicationStage, Set<ApplicationStage>> ALLOWED = new EnumMap<>(ApplicationStage.class);

    static {
        ALLOWED.put(SUBMITTED, EnumSet.of(SCREENING, WITHDRAWN));
        ALLOWED.put(SCREENING, EnumSet.of(UNDERWRITING, SUBMITTED, DECLINED, WITHDRAWN));
        ALLOWED.put(UNDERWRITING, EnumSet.of(APPROVED, SCREENING, DECLINED, WITHDRAWN));
        ALLOWED.put(APPROVED, EnumSet.of(DISBURSED, UNDERWRITING, WITHDRAWN));
        ALLOWED.put(DISBURSED, EnumSet.noneOf(ApplicationStage.class));
        ALLOWED.put(DECLINED, EnumSet.noneOf(ApplicationStage.class));
        ALLOWED.put(WITHDRAWN, EnumSet.noneOf(ApplicationStage.class));
    }

    private StagePolicy() {
    }

    public static Set<ApplicationStage> allowedFrom(ApplicationStage from) {
        Set<ApplicationStage> allowed = ALLOWED.get(from);
        return allowed.isEmpty() ? EnumSet.noneOf(ApplicationStage.class) : EnumSet.copyOf(allowed);
    }

    public static boolean isAllowed(ApplicationStage from, ApplicationStage to) {
        return ALLOWED.get(from).contains(to);
    }

    /** A step back towards SUBMITTED. */
    public static boolean isBackward(ApplicationStage from, ApplicationStage to) {
        int fromIndex = ApplicationStage.FORWARD.indexOf(from);
        int toIndex = ApplicationStage.FORWARD.indexOf(to);
        return fromIndex >= 0 && toIndex >= 0 && toIndex < fromIndex;
    }

    /** Declining, withdrawing and going back all need a reason a person wrote. */
    public static boolean needsReason(ApplicationStage from, ApplicationStage to) {
        return to == DECLINED || to == WITHDRAWN || isBackward(from, to);
    }

    /** A customer may withdraw an application until it is approved. Staff may withdraw an approved one too. */
    public static boolean customerMayWithdraw(ApplicationStage stage) {
        return stage == SUBMITTED || stage == SCREENING || stage == UNDERWRITING;
    }
}
