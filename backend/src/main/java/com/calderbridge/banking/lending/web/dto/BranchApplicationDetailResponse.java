package com.calderbridge.banking.lending.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * One application, for a branch: the credit band but never the score, and the history with its reasons but
 * without who did what. Those fields are not empty; they are not there at all.
 */
public class BranchApplicationDetailResponse {

    private String applicationRef;
    private String customerRef;
    private String customerName;
    private String branchRef;
    private String branchName;
    private boolean customerHasNationalInsuranceNumber;
    private String product;
    private BigDecimal requestedAmount;
    private BigDecimal agreedAmount;
    private int termMonths;
    private String purpose;
    private String stage;
    private String channel;
    private Instant submittedAt;
    private Instant updatedAt;
    private LocalDate disbursedOn;
    private String creditBand;
    private Instant creditCheckedAt;
    private List<BranchStageChangeResponse> history;

    public String getApplicationRef() {
        return applicationRef;
    }

    public void setApplicationRef(String applicationRef) {
        this.applicationRef = applicationRef;
    }

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getBranchRef() {
        return branchRef;
    }

    public void setBranchRef(String branchRef) {
        this.branchRef = branchRef;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public boolean isCustomerHasNationalInsuranceNumber() {
        return customerHasNationalInsuranceNumber;
    }

    public void setCustomerHasNationalInsuranceNumber(boolean customerHasNationalInsuranceNumber) {
        this.customerHasNationalInsuranceNumber = customerHasNationalInsuranceNumber;
    }

    public String getProduct() {
        return product;
    }

    public void setProduct(String product) {
        this.product = product;
    }

    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }

    public void setRequestedAmount(BigDecimal requestedAmount) {
        this.requestedAmount = requestedAmount;
    }

    public BigDecimal getAgreedAmount() {
        return agreedAmount;
    }

    public void setAgreedAmount(BigDecimal agreedAmount) {
        this.agreedAmount = agreedAmount;
    }

    public int getTermMonths() {
        return termMonths;
    }

    public void setTermMonths(int termMonths) {
        this.termMonths = termMonths;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDate getDisbursedOn() {
        return disbursedOn;
    }

    public void setDisbursedOn(LocalDate disbursedOn) {
        this.disbursedOn = disbursedOn;
    }

    public String getCreditBand() {
        return creditBand;
    }

    public void setCreditBand(String creditBand) {
        this.creditBand = creditBand;
    }

    public Instant getCreditCheckedAt() {
        return creditCheckedAt;
    }

    public void setCreditCheckedAt(Instant creditCheckedAt) {
        this.creditCheckedAt = creditCheckedAt;
    }

    public List<BranchStageChangeResponse> getHistory() {
        return history;
    }

    public void setHistory(List<BranchStageChangeResponse> history) {
        this.history = history;
    }
}
