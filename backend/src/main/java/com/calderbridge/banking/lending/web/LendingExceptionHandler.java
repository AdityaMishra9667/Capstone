package com.calderbridge.banking.lending.web;

import com.calderbridge.banking.lending.service.LendingRefusal;
import com.calderbridge.banking.onboarding.web.BankExceptionHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Errors from the lending endpoints. Same shape as everywhere else: {@code {"error": "CODE", "message": "..."}}. A
 * BUREAU_UNAVAILABLE answer also says, in {@code Retry-After}, how many seconds to wait before trying again.
 */
@RestControllerAdvice
public class LendingExceptionHandler {

    @ExceptionHandler(LendingRefusal.class)
    public ResponseEntity<Map<String, Object>> refused(LendingRefusal ex) {
        ResponseEntity<Map<String, Object>> response = BankExceptionHandler.error(ex.status(), ex.code(), ex.getMessage());
        if ("BUREAU_UNAVAILABLE".equals(ex.code())) {
            return ResponseEntity.status(response.getStatusCode()).header("Retry-After", "60").body(response.getBody());
        }
        return response;
    }
}
