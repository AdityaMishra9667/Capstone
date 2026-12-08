package com.calderbridge.banking.auth.web;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.lending.service.ApprovalAuthority;
import com.calderbridge.banking.auth.service.AuthService;
import com.calderbridge.banking.auth.service.CurrentActor;
import com.calderbridge.banking.auth.web.dto.LoginRequest;
import com.calderbridge.banking.auth.web.dto.LoginResponse;
import com.calderbridge.banking.auth.web.dto.RegisterRequest;
import com.calderbridge.banking.auth.web.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Log in, register as a customer, and find out who you are")
public class AuthController {

    private final AuthService authService;
    private final CurrentActor currentActor;

    public AuthController(AuthService authService, CurrentActor currentActor) {
        this.authService = authService;
        this.currentActor = currentActor;
    }

    @PostMapping("/login")
    @Operation(summary = "Exchange an email and password for an eight-hour bearer token")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The token and the user"),
            @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED"),
            @ApiResponse(responseCode = "401", description = "INVALID_CREDENTIALS")
    })
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return toResponse(authService.login(request.getEmail(), request.getPassword()));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a customer account and log it in")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "The new account's token"),
            @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED"),
            @ApiResponse(responseCode = "409", description = "USERNAME_TAKEN or EMAIL_TAKEN")
    })
    public LoginResponse register(@Valid @RequestBody RegisterRequest request) {
        return toResponse(authService.register(request.getUsername(), request.getEmail(), request.getPassword(),
                request.getDisplayName()));
    }

    @GetMapping("/me")
    @Operation(summary = "The signed-in user, as the server sees them now")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The user"),
            @ApiResponse(responseCode = "401", description = "UNAUTHENTICATED: no token, an expired one, or the account was disabled")
    })
    public UserResponse me() {
        return toUser(currentActor.get());
    }

    private LoginResponse toResponse(AuthService.LoginResult result) {
        LoginResponse response = new LoginResponse();
        response.setToken(result.token().token());
        response.setExpiresAt(result.token().expiresAt());
        response.setUser(toUser(result.user()));
        return response;
    }

    private UserResponse toUser(Actor actor) {
        UserResponse user = new UserResponse();
        user.setUsername(actor.username());
        user.setEmail(actor.email());
        user.setDisplayName(actor.displayName());
        user.setRole(actor.role().name());
        user.setBranchRef(actor.branchRef());
        user.setBranchName(actor.branchName());
        if (actor.isLending()) {
            user.setCreditManager(actor.creditManager());
            user.setApprovalLimit(actor.creditManager() ? null : ApprovalAuthority.OFFICER_LIMIT);
        }
        return user;
    }
}
