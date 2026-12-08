package com.calderbridge.banking.lending.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * One application, for the Lending team: everything, including the credit checks with their scores, who did what
 * and the version an edit must send back. Branches get {@link BranchApplicationDetailResponse} instead.
 */
public class ApplicationDetailResponse {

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
    private String submittedBy;
    private Instant updatedAt;
    private LocalDate disbursedOn;
    private long version;
    private List<CreditCheckResponse> creditChecks;
    private List<StageChangeResponse> history;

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

    public String getSubmittedBy() {
        return submittedBy;
    }

    public void setSubmittedBy(String submittedBy) {
        this.submittedBy = submittedBy;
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

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    public List<CreditCheckResponse> getCreditChecks() {
        return creditChecks;
    }

    public void setCreditChecks(List<CreditCheckResponse> creditChecks) {
        this.creditChecks = creditChecks;
    }

    public List<StageChangeResponse> getHistory() {
        return history;
    }

    public void setHistory(List<StageChangeResponse> history) {
        this.history = history;
    }
}
