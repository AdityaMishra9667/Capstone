package com.calderbridge.banking.lending.domain;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Where an application is. The open stages, in order: SUBMITTED, SCREENING, UNDERWRITING, APPROVED. Then DISBURSED
 * (paid out), or DECLINED or WITHDRAWN. The last three are final. Which moves are allowed is in
 * {@code StagePolicy}.
 */
public enum ApplicationStage {

    SUBMITTED,
    SCREENING,
    UNDERWRITING,
    APPROVED,
    DISBURSED,
    DECLINED,
    WITHDRAWN;

    /** The stages that count as "in flight": money the bank may yet lend. */
    public static final Set<ApplicationStage> OPEN = EnumSet.of(SUBMITTED, SCREENING, UNDERWRITING, APPROVED);

    /** The forward path, one step at a time. */
    public static final List<ApplicationStage> FORWARD = List.of(SUBMITTED, SCREENING, UNDERWRITING, APPROVED, DISBURSED);

    public boolean isFinal() {
        return this == DISBURSED || this == DECLINED || this == WITHDRAWN;
    }

    public boolean isOpen() {
        return OPEN.contains(this);
    }
}
