package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.auth.service.CurrentActor;
import com.calderbridge.banking.auth.service.UserNames;
import com.calderbridge.banking.onboarding.domain.CustomerNote;
import com.calderbridge.banking.onboarding.domain.NoteType;
import com.calderbridge.banking.onboarding.service.CustomerNoteService;
import com.calderbridge.banking.onboarding.service.FieldValidationException;
import com.calderbridge.banking.onboarding.web.dto.NoteCreateRequest;
import com.calderbridge.banking.onboarding.web.dto.NoteResponse;
import com.calderbridge.banking.onboarding.web.mapper.CustomerNoteMapper;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/customers/{customerRef}/notes")
@Tag(name = "Customer notes", description = "Branch visits, calls, emails and checks against a customer")
public class CustomerNoteController {

    private final CustomerNoteService customerNoteService;
    private final CustomerNoteMapper customerNoteMapper;
    private final CurrentActor currentActor;
    private final UserNames userNames;

    public CustomerNoteController(CustomerNoteService customerNoteService, CustomerNoteMapper customerNoteMapper,
                                  CurrentActor currentActor, UserNames userNames) {
        this.customerNoteService = customerNoteService;
        this.customerNoteMapper = customerNoteMapper;
        this.currentActor = currentActor;
        this.userNames = userNames;
    }

    @GetMapping
    @Operation(summary = "Everything logged against this customer, newest first")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The note history"),
            @ApiResponse(responseCode = "403", description = "NOT_YOUR_BRANCH"),
            @ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND")
    })
    public List<NoteResponse> list(@PathVariable String customerRef) {
        List<CustomerNote> notes = customerNoteService.list(currentActor.get(), customerRef);
        return customerNoteMapper.toResponses(notes,
                userNames.of(notes.stream().map(CustomerNote::getCreatedBy).toList()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Log a contact with this customer",
            description = "type is BRANCH_VISIT, PHONE_CALL, EMAIL or KYC_CHECK. occurredAt is an instant (UTC) and "
                    + "defaults to now; it may not be in the future.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "The logged note"),
            @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED"),
            @ApiResponse(responseCode = "403", description = "NOT_YOUR_BRANCH"),
            @ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND")
    })
    public NoteResponse log(@PathVariable String customerRef, @Valid @RequestBody NoteCreateRequest request) {
        Actor actor = currentActor.get();
        NoteType type;
        try {
            type = NoteType.valueOf(request.getType().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new FieldValidationException("type", "Choose a branch visit, phone call, email or KYC check.");
        }
        CustomerNote note = customerNoteService.log(actor, customerRef, type, request.getSubject(),
                request.getDetail(), request.getOccurredAt());
        return customerNoteMapper.toResponse(note, userNames.of(List.of(actor.username())));
    }
}
