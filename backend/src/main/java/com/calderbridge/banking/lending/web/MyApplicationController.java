package com.calderbridge.banking.lending.web;

import com.calderbridge.banking.auth.service.CurrentActor;
import com.calderbridge.banking.lending.service.CustomerApplicationService;
import com.calderbridge.banking.lending.web.dto.MyApplicationCreateRequest;
import com.calderbridge.banking.lending.web.dto.MyApplicationDetailResponse;
import com.calderbridge.banking.lending.web.dto.MyApplicationSummaryResponse;
import com.calderbridge.banking.lending.web.dto.MyProfileResponse;
import com.calderbridge.banking.lending.web.dto.WithdrawRequest;
import com.calderbridge.banking.lending.web.mapper.ApplicationMapper;
import com.calderbridge.banking.onboarding.domain.Customer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** A signed-in customer's own record and applications, in the customer view. */
@RestController
@Tag(name = "My applications", description = "For a signed-in customer")
public class MyApplicationController {

    private final CustomerApplicationService service;
    private final ApplicationMapper mapper;
    private final CurrentActor currentActor;

    public MyApplicationController(CustomerApplicationService service, ApplicationMapper mapper,
                                   CurrentActor currentActor) {
        this.service = service;
        this.mapper = mapper;
        this.currentActor = currentActor;
    }

    @GetMapping("/api/my/profile")
    @Operation(summary = "The customer record your applications belong to: the one registered under your email")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Your customer record"),
            @ApiResponse(responseCode = "404", description = "NO_CUSTOMER_RECORD: no customer is registered under your email")
    })
    public MyProfileResponse profile() {
        Customer customer = service.profile(currentActor.get());
        MyProfileResponse response = new MyProfileResponse();
        response.setCustomerRef(customer.getCustomerRef());
        response.setFirstName(customer.getFirstName());
        response.setLastName(customer.getLastName());
        response.setEmail(customer.getEmail());
        response.setBranchName(customer.getBranch().getName());
        return response;
    }

    @GetMapping("/api/my/applications")
    @Operation(summary = "Your applications, newest first (empty if no customer is registered under your email)")
    public List<MyApplicationSummaryResponse> mine() {
        return mapper.toMySummaries(service.mine(currentActor.get()));
    }

    @GetMapping("/api/my/applications/{applicationRef}")
    @Operation(summary = "One of your applications, with its journey")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The application"),
            @ApiResponse(responseCode = "404", description = "APPLICATION_NOT_FOUND, also for someone else's")
    })
    public MyApplicationDetailResponse mineOne(@PathVariable String applicationRef) {
        return mapper.toMyDetail(service.mineOne(currentActor.get(), applicationRef));
    }

    @PostMapping("/api/my/applications")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Apply for a loan",
            description = "On your own customer record. The amount and the term must be within the product's limits.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Your new application"),
            @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED"),
            @ApiResponse(responseCode = "404", description = "NO_CUSTOMER_RECORD"),
            @ApiResponse(responseCode = "409", description = "CUSTOMER_CLOSED or DUPLICATE_APPLICATION")
    })
    public MyApplicationDetailResponse apply(@Valid @RequestBody MyApplicationCreateRequest request) {
        return mapper.toMyDetail(service.apply(currentActor.get(), ApplicationController.product(request.getProduct()),
                request.getRequestedAmount(), request.getTermMonths(), request.getPurpose()));
    }

    @PostMapping("/api/my/applications/{applicationRef}/withdraw")
    @Operation(summary = "Withdraw one of your applications, until it is approved")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The application, WITHDRAWN"),
            @ApiResponse(responseCode = "404", description = "APPLICATION_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "CANNOT_WITHDRAW")
    })
    public MyApplicationDetailResponse withdraw(@PathVariable String applicationRef,
                                                @Valid @RequestBody(required = false) WithdrawRequest request) {
        return mapper.toMyDetail(service.withdraw(currentActor.get(), applicationRef,
                request == null ? null : request.getReason()));
    }
}
