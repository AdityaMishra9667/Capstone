package com.calderbridge.banking.onboarding.service;

public class BranchNotFoundException extends RuntimeException {

    public BranchNotFoundException(String branchRef) {
        super("No branch with reference " + branchRef + ".");
    }
}
