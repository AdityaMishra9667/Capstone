package com.calderbridge.banking.onboarding.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public class NoteCreateRequest {

    /** BRANCH_VISIT, PHONE_CALL, EMAIL or KYC_CHECK. */
    @NotBlank(message = "Choose the kind of contact")
    private String type;

    @NotBlank(message = "Enter a subject")
    @Size(max = 200, message = "The subject must be 200 characters or fewer")
    private String subject;

    @Size(max = 2000, message = "The detail must be 2000 characters or fewer")
    private String detail;

    /** An instant, in UTC. Defaults to now when omitted. */
    private Instant occurredAt;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }
}
