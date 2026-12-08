package com.calderbridge.banking.onboarding.web.dto;

import java.math.BigDecimal;

/**
 * What the customer list shows for each row.
 *
 * <p>A plain mutable POJO rather than a record: the team wanted the response shape to be
 * obvious at a glance, and records make the JSON contract harder to read for people who
 * are not fluent in them.
 */
public class CustomerSummaryResponse {

    private String customerRef;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private BigDecimal openingDeposit;
    private String status;
    private String branchRef;
    private String branchName;

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public BigDecimal getOpeningDeposit() {
        return openingDeposit;
    }

    public void setOpeningDeposit(BigDecimal openingDeposit) {
        this.openingDeposit = openingDeposit;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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
}
