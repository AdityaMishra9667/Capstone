package com.calderbridge.banking.auth.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/** Someone creating a customer account to follow their loan applications. Text is trimmed, and the username lower-cased, as it is bound. */
public class RegisterRequest {

    @NotBlank(message = "Choose a username")
    @Pattern(regexp = "[a-z0-9._-]{3,40}",
            message = "Use 3 to 40 lower-case letters, digits, dots, dashes or underscores")
    private String username;

    @NotBlank(message = "Enter your email")
    @Size(max = 160, message = "Email must be 160 characters or fewer")
    @Email(message = "Enter a valid email address")
    @Pattern(regexp = ".+@.+\\..+", message = "Enter a valid email address")
    private String email;

    @NotBlank(message = "Enter your name")
    @Size(max = 120, message = "Name must be 120 characters or fewer")
    private String displayName;

    // Not trimmed: spaces may be part of a password. 72 bytes is all bcrypt reads.
    @NotBlank(message = "Choose a password")
    @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters")
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username == null ? null : username.trim().toLowerCase(Locale.ROOT);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName == null ? null : displayName.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
