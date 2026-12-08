package com.calderbridge.banking.auth.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

/**
 * Who is signed in.
 *
 * <ul>
 *   <li>{@code branchRef} and {@code branchName}: a BRANCH user's branch. Absent for everyone else.</li>
 *   <li>{@code creditManager}: present for LENDING users only.</li>
 *   <li>{@code approvalLimit}: the most a LENDING officer may approve, as money. Absent for a credit manager, who
 *       has no limit, and for everyone who cannot approve at all.</li>
 * </ul>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {

    private String username;
    private String email;
    private String displayName;
    private String role;
    private String branchRef;
    private String branchName;
    private Boolean creditManager;
    private BigDecimal approvalLimit;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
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

    public Boolean getCreditManager() {
        return creditManager;
    }

    public void setCreditManager(Boolean creditManager) {
        this.creditManager = creditManager;
    }

    public BigDecimal getApprovalLimit() {
        return approvalLimit;
    }

    public void setApprovalLimit(BigDecimal approvalLimit) {
        this.approvalLimit = approvalLimit;
    }
}
