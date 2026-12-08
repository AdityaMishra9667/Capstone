package com.calderbridge.banking.lending.service;

import org.springframework.http.HttpStatus;

/**
 * A lending request the bank refuses, with the status and the code the API answers with. One class, so the codes and
 * their statuses are listed in one place; {@code LendingExceptionHandler} turns it into
 * {@code {"error": "CODE", "message": "..."}}.
 */
public class LendingRefusal extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    private LendingRefusal(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public static LendingRefusal notFound(String applicationRef) {
        return new LendingRefusal(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND",
                "No application with reference " + applicationRef + ".");
    }

    /** The public lookup: the same answer whether the reference or the date of birth was wrong. */
    public static LendingRefusal noMatch() {
        return new LendingRefusal(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND",
                "No application matches that reference and date of birth.");
    }

    public static LendingRefusal noCustomerRecord() {
        return new LendingRefusal(HttpStatus.NOT_FOUND, "NO_CUSTOMER_RECORD",
                "We cannot find a Calderbridge customer with your email address. To apply for a loan you need to "
                        + "be a customer: visit a branch, or ask them to use the email you registered with.");
    }

    public static LendingRefusal staleStage(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "STALE_STAGE", message);
    }

    public static LendingRefusal invalidMove(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "INVALID_STAGE_MOVE", message);
    }

    public static LendingRefusal closed(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "APPLICATION_CLOSED", message);
    }

    public static LendingRefusal locked(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "APPLICATION_LOCKED", message);
    }

    public static LendingRefusal changed(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "APPLICATION_CHANGED", message);
    }

    public static LendingRefusal creditCheckRequired(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "CREDIT_CHECK_REQUIRED", message);
    }

    public static LendingRefusal creditCheckNotAllowed(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "CREDIT_CHECK_NOT_ALLOWED", message);
    }

    public static LendingRefusal noNationalInsuranceNumber(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "NO_NI_NUMBER", message);
    }

    public static LendingRefusal duplicate(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "DUPLICATE_APPLICATION", message);
    }

    public static LendingRefusal customerClosed(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "CUSTOMER_CLOSED", message);
    }

    public static LendingRefusal cannotWithdraw(String message) {
        return new LendingRefusal(HttpStatus.CONFLICT, "CANNOT_WITHDRAW", message);
    }

    public static LendingRefusal selfApproval(String message) {
        return new LendingRefusal(HttpStatus.FORBIDDEN, "SELF_APPROVAL", message);
    }

    public static LendingRefusal approvalLimitExceeded(String message) {
        return new LendingRefusal(HttpStatus.FORBIDDEN, "APPROVAL_LIMIT_EXCEEDED", message);
    }

    public static LendingRefusal bureauUnavailable() {
        return new LendingRefusal(HttpStatus.SERVICE_UNAVAILABLE, "BUREAU_UNAVAILABLE",
                "The credit bureau did not answer. Nothing has changed: the application stays at screening. "
                        + "Try again in a few minutes.");
    }
}
