package com.calderbridge.banking.lending.web;

import com.calderbridge.banking.lending.service.StatusLookupService;
import com.calderbridge.banking.lending.web.dto.StatusLookupResponse;
import com.calderbridge.banking.lending.web.mapper.ApplicationMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** The public status lookup. No login. */
@RestController
@Tag(name = "Application status", description = "For anyone with the reference and the applicant's date of birth")
public class StatusController {

    private final StatusLookupService lookupService;
    private final ApplicationMapper mapper;

    public StatusController(StatusLookupService lookupService, ApplicationMapper mapper) {
        this.lookupService = lookupService;
        this.mapper = mapper;
    }

    @GetMapping("/api/status")
    @Operation(summary = "Where an application has got to",
            description = "reference is LA-00042; dateOfBirth is a calendar date, 1985-03-14. A reference that does "
                    + "not exist and a date of birth that does not match get the same 404.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The status the customer would see"),
            @ApiResponse(responseCode = "400", description = "INVALID_PARAMETER"),
            @ApiResponse(responseCode = "404", description = "APPLICATION_NOT_FOUND")
    })
    public StatusLookupResponse lookup(@RequestParam String reference,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth) {
        return mapper.toLookup(lookupService.lookup(reference, dateOfBirth));
    }
}
