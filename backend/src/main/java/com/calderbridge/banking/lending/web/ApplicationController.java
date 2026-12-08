package com.calderbridge.banking.lending.web;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.auth.service.CurrentActor;
import com.calderbridge.banking.auth.service.UserNames;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.CreditCheck;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.Product;
import com.calderbridge.banking.lending.domain.StageChange;
import com.calderbridge.banking.lending.service.ApplicationService;
import com.calderbridge.banking.lending.web.dto.ApplicationCreateRequest;
import com.calderbridge.banking.lending.web.dto.ApplicationSummaryResponse;
import com.calderbridge.banking.lending.web.dto.ApplicationUpdateRequest;
import com.calderbridge.banking.lending.web.dto.InFlightResponse;
import com.calderbridge.banking.lending.web.dto.StageChangeRequest;
import com.calderbridge.banking.lending.web.mapper.ApplicationMapper;
import com.calderbridge.banking.onboarding.service.FieldValidationException;
import com.calderbridge.banking.onboarding.web.Params;
import com.calderbridge.banking.onboarding.web.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Loan applications for the Lending team and branches. The same endpoints answer both, with different responses: the
 * Lending team get the scores, the version and who did what; a branch gets the branch view, without them.
 */
@RestController
@Tag(name = "Applications", description = "Loan applications, for the Lending team and branches")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final ApplicationMapper mapper;
    private final CurrentActor currentActor;
    private final UserNames userNames;

    public ApplicationController(ApplicationService applicationService, ApplicationMapper mapper,
                                 CurrentActor currentActor, UserNames userNames) {
        this.applicationService = applicationService;
        this.mapper = mapper;
        this.currentActor = currentActor;
        this.userNames = userNames;
    }

    @GetMapping("/api/applications")
    @Operation(summary = "One page of applications, newest first",
            description = "Every filter is optional. q matches the application or customer reference or the "
                    + "customer's names. A branch user always gets their own branch's applications.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "A page of applications"),
            @ApiResponse(responseCode = "400", description = "INVALID_PARAMETER"),
            @ApiResponse(responseCode = "403", description = "FORBIDDEN, or NOT_YOUR_BRANCH")
    })
    public PageResponse<ApplicationSummaryResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String stage,
            @RequestParam(required = false) String product,
            @RequestParam(required = false) String branchRef) {
        Page<LoanApplication> found = applicationService.list(currentActor.get(), page, size, Params.optionalText(q),
                Params.optionalEnum(ApplicationStage.class, stage, "stage"),
                Params.optionalEnum(Product.class, product, "product"), Params.optionalText(branchRef));
        return new PageResponse<>(mapper.toSummaries(found.getContent()), found.getNumber(), found.getSize(),
                found.getTotalElements(), found.getTotalPages());
    }

    @GetMapping("/api/customers/{customerRef}/applications")
    @Operation(summary = "Every application one customer has made, newest first")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The applications"),
            @ApiResponse(responseCode = "403", description = "NOT_YOUR_BRANCH"),
            @ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND")
    })
    public List<ApplicationSummaryResponse> forCustomer(@PathVariable String customerRef) {
        return mapper.toSummaries(applicationService.forCustomer(currentActor.get(), customerRef));
    }

    @GetMapping("/api/applications/{applicationRef}")
    @Operation(summary = "One application with its credit checks and its full stage history, oldest first",
            description = "The Lending team get ApplicationDetailResponse; a branch gets BranchApplicationDetailResponse.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The application (the branch view, for a branch)"),
            @ApiResponse(responseCode = "403", description = "NOT_YOUR_BRANCH"),
            @ApiResponse(responseCode = "404", description = "APPLICATION_NOT_FOUND")
    })
    public Object get(@PathVariable String applicationRef) {
        Actor actor = currentActor.get();
        return detail(actor, applicationService.get(actor, applicationRef));
    }

    @PostMapping("/api/applications")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Take an application for a customer",
            description = "The customer's account must not be CLOSED, the amount and the term must be within the "
                    + "product's limits, and the customer must not already have an open application for the product.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "The new application, SUBMITTED"),
            @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED or MALFORMED_REQUEST"),
            @ApiResponse(responseCode = "403", description = "NOT_YOUR_BRANCH"),
            @ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "CUSTOMER_CLOSED or DUPLICATE_APPLICATION")
    })
    public Object submit(@Valid @RequestBody ApplicationCreateRequest request) {
        Actor actor = currentActor.get();
        return detail(actor, applicationService.submit(actor, request.getCustomerRef(), product(request.getProduct()),
                request.getRequestedAmount(), request.getTermMonths(), request.getPurpose()));
    }

    @PutMapping("/api/applications/{applicationRef}")
    @Operation(summary = "Correct an application (Lending only)",
            description = "Send every field, and the version the application had when you opened it. agreedAmount "
                    + "only during underwriting. Not once approved (APPLICATION_LOCKED) or closed (APPLICATION_CLOSED).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The application as it now is"),
            @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED"),
            @ApiResponse(responseCode = "404", description = "APPLICATION_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "APPLICATION_CHANGED, APPLICATION_LOCKED or APPLICATION_CLOSED")
    })
    public Object edit(@PathVariable String applicationRef, @Valid @RequestBody ApplicationUpdateRequest request) {
        Actor actor = currentActor.get();
        return detail(actor, applicationService.edit(actor, applicationRef, request.getVersion(),
                request.getRequestedAmount(), request.getTermMonths(), request.getPurpose(), request.getAgreedAmount()));
    }

    @PostMapping("/api/applications/{applicationRef}/stage")
    @Operation(summary = "Move an application to another stage",
            description = "fromStage is the stage you saw. The Lending team may make any move the workflow allows; a "
                    + "branch may only withdraw. See the README for the rules.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The application as it now is"),
            @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED or INVALID_PARAMETER"),
            @ApiResponse(responseCode = "403", description = "NOT_YOUR_BRANCH, LENDING_ONLY, SELF_APPROVAL or APPROVAL_LIMIT_EXCEEDED"),
            @ApiResponse(responseCode = "404", description = "APPLICATION_NOT_FOUND"),
            @ApiResponse(responseCode = "409",
                    description = "STALE_STAGE, APPLICATION_CLOSED, INVALID_STAGE_MOVE or CREDIT_CHECK_REQUIRED")
    })
    public Object move(@PathVariable String applicationRef, @Valid @RequestBody StageChangeRequest request) {
        Actor actor = currentActor.get();
        return detail(actor, applicationService.move(actor, applicationRef,
                Params.requiredEnum(ApplicationStage.class, request.getFromStage(), "fromStage"),
                Params.requiredEnum(ApplicationStage.class, request.getToStage(), "toStage"),
                request.getReason(), request.getAgreedAmount()));
    }

    @PostMapping("/api/applications/{applicationRef}/credit-check")
    @Operation(summary = "Run a credit check (Lending only)",
            description = "Only at SCREENING. The bureau can take several seconds, and sometimes does not answer at "
                    + "all (503 BUREAU_UNAVAILABLE, with Retry-After). Every completed check is kept: each one is a "
                    + "search on the customer's credit file.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The application, with the new check first"),
            @ApiResponse(responseCode = "404", description = "APPLICATION_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "CREDIT_CHECK_NOT_ALLOWED or NO_NI_NUMBER"),
            @ApiResponse(responseCode = "503", description = "BUREAU_UNAVAILABLE")
    })
    public Object creditCheck(@PathVariable String applicationRef) {
        Actor actor = currentActor.get();
        return detail(actor, applicationService.creditCheck(actor, applicationRef));
    }

    @GetMapping("/api/lending/in-flight")
    @Operation(summary = "How much is in flight, by stage and by product (Lending only)",
            description = "Open applications only: SUBMITTED, SCREENING, UNDERWRITING and APPROVED. Each counts at its "
                    + "agreed amount where underwriting has set one, and its requested amount otherwise.")
    public InFlightResponse inFlight() {
        return mapper.toInFlight(applicationService.inFlight());
    }

    private Object detail(Actor actor, ApplicationService.ApplicationView view) {
        if (!actor.isLending()) {
            return mapper.toBranchDetail(view);
        }
        List<String> usernames = new ArrayList<>();
        usernames.add(view.application().getCreatedBy());
        for (StageChange change : view.history()) {
            usernames.add(change.getChangedBy());
        }
        for (CreditCheck check : view.creditChecks()) {
            usernames.add(check.getCheckedBy());
        }
        return mapper.toLendingDetail(view, userNames.of(usernames));
    }

    static Product product(String value) {
        try {
            return Product.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new FieldValidationException("product", "Choose a personal loan, car loan, home improvement loan or "
                    + "small business loan.");
        }
    }
}
