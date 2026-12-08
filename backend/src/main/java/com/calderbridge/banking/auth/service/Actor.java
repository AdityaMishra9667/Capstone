package com.calderbridge.banking.auth.service;

import com.calderbridge.banking.auth.domain.AppUser;
import com.calderbridge.banking.auth.domain.UserRole;

/**
 * Who is making the current request, as the services need to know it. Built from the user's row on every request
 * (never from the token's claims), so a disabled user, or a changed role, branch or approval authority, takes
 * effect at once.
 *
 * @param branchId      the BRANCH user's branch; null for every other role
 * @param branchRef     the same branch's reference and name, for messages and for the UI
 * @param creditManager a LENDING user who may approve above the officer limit
 */
public record Actor(String username, String email, String displayName, UserRole role, Long branchId,
                    String branchRef, String branchName, boolean creditManager) {

    public static Actor of(AppUser user) {
        return new Actor(user.getUsername(), user.getEmail(), user.getDisplayName(), user.getRole(),
                user.getBranch() == null ? null : user.getBranch().getId(),
                user.getBranch() == null ? null : user.getBranch().getBranchRef(),
                user.getBranch() == null ? null : user.getBranch().getName(),
                user.isCreditManager());
    }

    public boolean isLending() {
        return role == UserRole.LENDING;
    }

    public boolean isBranch() {
        return role == UserRole.BRANCH;
    }

    public boolean isCustomer() {
        return role == UserRole.CUSTOMER;
    }
}
