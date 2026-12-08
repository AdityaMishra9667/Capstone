package com.calderbridge.banking.onboarding.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class BranchResponse {

    private String branchRef;
    private String name;
    private String town;
    private String region;
    private String sortCode;
    private LocalDate openedOn;
    private long customerCount;
    private BigDecimal totalOnDeposit;

    public String getBranchRef() {
        return branchRef;
    }

    public void setBranchRef(String branchRef) {
        this.branchRef = branchRef;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTown() {
        return town;
    }

    public void setTown(String town) {
        this.town = town;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getSortCode() {
        return sortCode;
    }

    public void setSortCode(String sortCode) {
        this.sortCode = sortCode;
    }

    public LocalDate getOpenedOn() {
        return openedOn;
    }

    public void setOpenedOn(LocalDate openedOn) {
        this.openedOn = openedOn;
    }

    public long getCustomerCount() {
        return customerCount;
    }

    public void setCustomerCount(long customerCount) {
        this.customerCount = customerCount;
    }

    public BigDecimal getTotalOnDeposit() {
        return totalOnDeposit;
    }

    public void setTotalOnDeposit(BigDecimal totalOnDeposit) {
        this.totalOnDeposit = totalOnDeposit;
    }
}
