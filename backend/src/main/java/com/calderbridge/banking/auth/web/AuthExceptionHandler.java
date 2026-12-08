package com.calderbridge.banking.auth.web;

import com.calderbridge.banking.auth.service.EmailTakenException;
import com.calderbridge.banking.auth.service.InvalidCredentialsException;
import com.calderbridge.banking.auth.service.UsernameTakenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/** Errors from logging in and registering. Missing or invalid tokens are handled in the security filter chain. */
@RestControllerAdvice
public class AuthExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCredentials(InvalidCredentialsException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "INVALID_CREDENTIALS");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler(UsernameTakenException.class)
    public ResponseEntity<Map<String, Object>> handleUsernameTaken(UsernameTakenException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "USERNAME_TAKEN");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(EmailTakenException.class)
    public ResponseEntity<Map<String, Object>> handleEmailTaken(EmailTakenException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "EMAIL_TAKEN");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }
}
