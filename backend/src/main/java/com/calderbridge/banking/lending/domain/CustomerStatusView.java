package com.calderbridge.banking.lending.domain;

/**
 * The status a customer (and the public lookup) is shown: coarser than the bank's stages, and with words the bank
 * chose. Screening and underwriting are both "in review"; a customer is never told which checks are running.
 */
public enum CustomerStatusView {

    RECEIVED("We have your application and will start looking at it shortly."),
    IN_REVIEW("We are assessing your application. We will contact you if we need anything else."),
    APPROVED("Your loan is approved. Your branch will be in touch to arrange the payment."),
    PAID_OUT("Your loan has been paid into your account."),
    DECLINED("We are not able to offer you this loan. We have written to you to explain why."),
    WITHDRAWN("This application was withdrawn. You are welcome to apply again at any time.");

    private final String message;

    CustomerStatusView(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }

    public static CustomerStatusView of(ApplicationStage stage) {
        return switch (stage) {
            case SUBMITTED -> RECEIVED;
            case SCREENING, UNDERWRITING -> IN_REVIEW;
            case APPROVED -> APPROVED;
            case DISBURSED -> PAID_OUT;
            case DECLINED -> DECLINED;
            case WITHDRAWN -> WITHDRAWN;
        };
    }
}
