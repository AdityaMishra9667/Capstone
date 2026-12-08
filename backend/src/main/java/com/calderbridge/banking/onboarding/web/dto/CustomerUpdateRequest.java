package com.calderbridge.banking.onboarding.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Staff correcting a customer's name and contact details. Send every field, and the version you opened. */
public class CustomerUpdateRequest {

    @NotNull(message = "Send the version of the customer you opened")
    private Long version;

    @NotBlank(message = "Enter the first name")
    @Size(max = 80, message = "The first name must be 80 characters or fewer")
    private String firstName;

    @NotBlank(message = "Enter the last name")
    @Size(max = 80, message = "The last name must be 80 characters or fewer")
    private String lastName;

    @NotBlank(message = "Enter the email")
    @Size(max = 160, message = "The email must be 160 characters or fewer")
    @Email(message = "Enter a valid email address")
    @Pattern(regexp = ".+@.+\\..+", message = "Enter a valid email address")
    private String email;

    @Size(max = 40, message = "The phone number must be 40 characters or fewer")
    @Pattern(regexp = "^$|^[0-9 +()-]{7,40}$", message = "Use digits, spaces, +, ( ) and - only")
    private String phone;

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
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
        this.email = email == null ? null : email.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? null : phone.trim();
    }
}
