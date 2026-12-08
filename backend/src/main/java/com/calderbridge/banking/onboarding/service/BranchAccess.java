package com.calderbridge.banking.onboarding.service;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.onboarding.domain.Customer;

/**
 * Which customers staff may see. {@code SecurityConfig} has already decided the role may call the endpoint; this
 * decides by the data.
 *
 * <ul>
 *   <li>The Lending team see every customer.</li>
 *   <li>A branch user sees the customers registered at their own branch, and those customers' applications.</li>
 * </ul>
 *
 * Customers never come through here: their endpoints find their own record by email, so someone else's is simply
 * not found.
 */
public final class BranchAccess {

    private BranchAccess() {
    }

    public static void requireCanSee(Actor actor, Customer customer) {
        if (actor.isBranch() && !customer.getBranch().getId().equals(actor.branchId())) {
            throw new NotYourBranchException(customer.getCustomerRef() + " is registered at "
                    + customer.getBranch().getName() + ", not " + actor.branchName() + ".");
        }
        if (actor.isCustomer()) {
            throw new LendingOnlyException("Customers see their own applications under My applications.");
        }
    }

    public static void requireLending(Actor actor, String what) {
        if (!actor.isLending()) {
            throw new LendingOnlyException("Only the Lending team can " + what + ".");
        }
    }
}
