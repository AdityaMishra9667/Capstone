package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.onboarding.service.BranchNotFoundException;
import com.calderbridge.banking.onboarding.service.CustomerChangedException;
import com.calderbridge.banking.onboarding.service.CustomerNotFoundException;
import com.calderbridge.banking.onboarding.service.FieldValidationException;
import com.calderbridge.banking.onboarding.service.InvalidParameterException;
import com.calderbridge.banking.onboarding.service.LendingOnlyException;
import com.calderbridge.banking.onboarding.service.NotYourBranchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Errors from the branch, customer and note endpoints, and the request errors every endpoint can raise. Lending has
 * its own advice ({@code LendingExceptionHandler}), and so does authentication.
 *
 * <p>Two shapes, and only two: {@code {"error": "CODE", "message": "..."}}, or for a form
 * {@code {"error": "VALIDATION_FAILED", "fields": {"field": "message"}}}.
 */
@RestControllerAdvice
public class BankExceptionHandler {

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<Map<String, Object>> customerNotFound(CustomerNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(BranchNotFoundException.class)
    public ResponseEntity<Map<String, Object>> branchNotFound(BranchNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "BRANCH_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(NotYourBranchException.class)
    public ResponseEntity<Map<String, Object>> notYourBranch(NotYourBranchException ex) {
        return error(HttpStatus.FORBIDDEN, "NOT_YOUR_BRANCH", ex.getMessage());
    }

    @ExceptionHandler(LendingOnlyException.class)
    public ResponseEntity<Map<String, Object>> lendingOnly(LendingOnlyException ex) {
        return error(HttpStatus.FORBIDDEN, "LENDING_ONLY", ex.getMessage());
    }

    @ExceptionHandler(CustomerChangedException.class)
    public ResponseEntity<Map<String, Object>> customerChanged(CustomerChangedException ex) {
        return error(HttpStatus.CONFLICT, "CUSTOMER_CHANGED", ex.getMessage());
    }

    /**
     * The database's own version check, for an edit that slipped past the service's. Which code depends on what was
     * being saved.
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> optimisticLock(ObjectOptimisticLockingFailureException ex) {
        String entity = String.valueOf(ex.getPersistentClassName());
        if (entity.endsWith(".Customer")) {
            return error(HttpStatus.CONFLICT, "CUSTOMER_CHANGED",
                    "Someone else changed this customer at the same moment. Reload it and try again.");
        }
        return error(HttpStatus.CONFLICT, "APPLICATION_CHANGED",
                "Someone else changed this application at the same moment. Reload it and try again.");
    }

    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<Map<String, Object>> invalidParameter(InvalidParameterException ex) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> typeMismatch(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", ex.getName() + " is not valid");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> missingParameter(MissingServletRequestParameterException ex) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", ex.getParameterName() + " is required");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "The request body is not valid JSON, or a value in it has the wrong type or format.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return fields(fields);
    }

    @ExceptionHandler(FieldValidationException.class)
    public ResponseEntity<Map<String, Object>> fieldValidation(FieldValidationException ex) {
        return fields(ex.getFields());
    }

    private static ResponseEntity<Map<String, Object>> fields(Map<String, String> fields) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "VALIDATION_FAILED");
        body.put("fields", fields);
        return ResponseEntity.badRequest().body(body);
    }

    public static ResponseEntity<Map<String, Object>> error(HttpStatus status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", code);
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
