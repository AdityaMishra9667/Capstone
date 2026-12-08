package com.calderbridge.banking.auth.domain;

import com.calderbridge.banking.onboarding.domain.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** Someone who can log in. Never renamed or deleted: disable instead, so history stays readable. */
@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Lower-case, unique. This is what applications and their history record as "who". */
    @Column(nullable = false, length = 80, unique = true)
    private String username;

    /**
     * Trimmed and lower-cased. This, not the username, is what a person logs in with. For a customer it is also
     * how their customer record, and so their applications, are found.
     */
    @Column(nullable = false, length = 160, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    /** The branch a BRANCH user works at. Null for everyone else (the schema enforces both). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    /**
     * A LENDING user who may approve above the officer limit (the "manager-grade sign-off" in the brief). False
     * for everyone else (the schema enforces it).
     */
    @Column(name = "credit_manager", nullable = false)
    private boolean creditManager;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AppUser() {
        // for JPA
    }

    public AppUser(String username, String email, String passwordHash, String displayName, UserRole role,
                   Branch branch, boolean creditManager, boolean enabled, Instant createdAt) {
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.role = role;
        this.branch = branch;
        this.creditManager = creditManager;
        this.enabled = enabled;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public UserRole getRole() {
        return role;
    }

    public Branch getBranch() {
        return branch;
    }

    public boolean isCreditManager() {
        return creditManager;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
