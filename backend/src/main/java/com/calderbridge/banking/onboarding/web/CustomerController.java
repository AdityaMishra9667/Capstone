package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.auth.service.CurrentActor;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import com.calderbridge.banking.onboarding.service.CustomerService;
import com.calderbridge.banking.onboarding.web.dto.CustomerDetailResponse;
import com.calderbridge.banking.onboarding.web.dto.CustomerSummaryResponse;
import com.calderbridge.banking.onboarding.web.dto.CustomerUpdateRequest;
import com.calderbridge.banking.onboarding.web.dto.PageResponse;
import com.calderbridge.banking.onboarding.web.mapper.CustomerMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
@Tag(name = "Customers", description = "Customers, for the Lending team and branches")
public class CustomerController {

    private final CustomerService customerService;
    private final CustomerMapper customerMapper;
    private final CurrentActor currentActor;

    public CustomerController(CustomerService customerService, CustomerMapper customerMapper,
                              CurrentActor currentActor) {
        this.customerService = customerService;
        this.customerMapper = customerMapper;
        this.currentActor = currentActor;
    }

    @GetMapping
    @Operation(summary = "One page of customers, in surname order",
            description = "Every filter is optional. q matches the customer reference, names or email. A branch user "
                    + "always gets their own branch's customers.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "A page of customers"),
            @ApiResponse(responseCode = "400", description = "INVALID_PARAMETER"),
            @ApiResponse(responseCode = "403", description = "FORBIDDEN, or NOT_YOUR_BRANCH")
    })
    public PageResponse<CustomerSummaryResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String branchRef) {
        Page<Customer> found = customerService.list(currentActor.get(), page, size, Params.optionalText(q),
                Params.optionalEnum(CustomerStatus.class, status, "status"), Params.optionalText(branchRef));
        return new PageResponse<>(customerMapper.toSummaries(found.getContent()), found.getNumber(),
                found.getSize(), found.getTotalElements(), found.getTotalPages());
    }

    @GetMapping("/{customerRef}")
    @Operation(summary = "One customer")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The customer"),
            @ApiResponse(responseCode = "403", description = "NOT_YOUR_BRANCH"),
            @ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND")
    })
    public CustomerDetailResponse get(@PathVariable String customerRef) {
        return customerMapper.toDetail(customerService.get(currentActor.get(), customerRef));
    }

    @PutMapping("/{customerRef}")
    @Operation(summary = "Correct a customer's name and contact details",
            description = "Send every field, and the version the customer had when you opened it.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The customer as they now are"),
            @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED"),
            @ApiResponse(responseCode = "403", description = "NOT_YOUR_BRANCH"),
            @ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "CUSTOMER_CHANGED")
    })
    public CustomerDetailResponse update(@PathVariable String customerRef,
                                         @Valid @RequestBody CustomerUpdateRequest request) {
        return customerMapper.toDetail(customerService.update(currentActor.get(), customerRef, request.getVersion(),
                request.getFirstName(), request.getLastName(), request.getEmail(), request.getPhone()));
    }
}
