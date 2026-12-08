package com.calderbridge.banking.web;

import com.calderbridge.banking.Fixtures;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.service.ApplicationService;
import com.calderbridge.banking.lending.service.LendingRefusal;
import com.calderbridge.banking.onboarding.service.BranchService;
import com.calderbridge.banking.onboarding.service.CustomerChangedException;
import com.calderbridge.banking.onboarding.service.FieldValidationException;
import com.calderbridge.banking.onboarding.service.NotYourBranchException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Every refusal has a status, a code and a message a person can read, in one of two shapes. */
class ErrorShapeTest extends WebSliceTest {

    private static final String MOVE = "{\"fromStage\":\"UNDERWRITING\",\"toStage\":\"APPROVED\",\"agreedAmount\":\"18000.00\"}";

    private void refusedWith(LendingRefusal refusal, int status) throws Exception {
        willThrow(refusal).given(applicationService).move(any(), any(), any(), any(), any(), any());
        mockMvc.perform(json(post("/api/applications/LA-00082/stage"), MOVE).header("Authorization", bearer(lending)))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.error").value(refusal.code()))
                .andExpect(jsonPath("$.message").value(not(emptyString())));
    }

    @Test
    void everyLendingRefusal_hasItsStatusAndCode() throws Exception {
        refusedWith(LendingRefusal.staleStage("moved"), 409);
        refusedWith(LendingRefusal.invalidMove("no"), 409);
        refusedWith(LendingRefusal.closed("closed"), 409);
        refusedWith(LendingRefusal.creditCheckRequired("check"), 409);
        refusedWith(LendingRefusal.selfApproval("you"), 403);
        refusedWith(LendingRefusal.approvalLimitExceeded("limit"), 403);
        refusedWith(LendingRefusal.notFound("LA-00082"), 404);
    }

    @Test
    void theBureauBeingDown_is503_withRetryAfter() throws Exception {
        given(applicationService.creditCheck(any(), any())).willThrow(LendingRefusal.bureauUnavailable());
        mockMvc.perform(post("/api/applications/LA-00078/credit-check").header("Authorization", bearer(lending)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.error").value("BUREAU_UNAVAILABLE"));
    }

    @Test
    void aMissingField_isVALIDATION_FAILED_withAMessagePerField_andNoMessageKey() throws Exception {
        mockMvc.perform(json(post("/api/applications"), "{\"customerRef\":\"CUST-00010\",\"requestedAmount\":\"12.345\"}")
                        .header("Authorization", bearer(lending)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields.product").value("Choose the product"))
                .andExpect(jsonPath("$.fields.requestedAmount").value("Enter the amount in pounds and pence, like 12500.00"))
                .andExpect(jsonPath("$.fields.termMonths").exists())
                .andExpect(jsonPath("$.message").doesNotExist());
    }

    @Test
    void anUnknownProduct_isAFieldError_notA500() throws Exception {
        mockMvc.perform(json(post("/api/applications"),
                        "{\"customerRef\":\"CUST-00010\",\"product\":\"MORTGAGE\",\"requestedAmount\":\"5000.00\",\"termMonths\":36,\"purpose\":\"x\"}")
                        .header("Authorization", bearer(lending)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.product").exists());
    }

    @Test
    void aRuleThatNeedsTheDatabase_isReportedLikeBeanValidation() throws Exception {
        given(applicationService.move(any(), any(), any(), any(), any(), any()))
                .willThrow(new FieldValidationException("reason", "Give a reason."));
        mockMvc.perform(json(post("/api/applications/LA-00082/stage"), MOVE).header("Authorization", bearer(lending)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.reason").value("Give a reason."));
    }

    @Test
    void anUnknownFilterValue_is400_notA500() throws Exception {
        mockMvc.perform(get("/api/applications").param("stage", "PENDING").header("Authorization", bearer(lending)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
        mockMvc.perform(get("/api/customers").param("status", "ACTIVES").header("Authorization", bearer(lending)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
        mockMvc.perform(json(post("/api/applications/LA-00082/stage"), "{\"fromStage\":\"X\",\"toStage\":\"APPROVED\"}")
                        .header("Authorization", bearer(lending)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    @Test
    void notJson_isMALFORMED_REQUEST() throws Exception {
        mockMvc.perform(json(post("/api/applications"), "{not json").header("Authorization", bearer(lending)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));
    }

    @Test
    void theStatusLookup_needsBothParameters_andARealDate() throws Exception {
        mockMvc.perform(get("/api/status").param("reference", "LA-00076"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
        mockMvc.perform(get("/api/status").param("reference", "LA-00076").param("dateOfBirth", "12/04/1990"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    @Test
    void anotherBranchsCustomer_isNOT_YOUR_BRANCH_andAnOldEdit_isCUSTOMER_CHANGED() throws Exception {
        given(customerService.get(any(), any())).willThrow(new NotYourBranchException("not yours"));
        mockMvc.perform(get("/api/customers/CUST-00002").header("Authorization", bearer(branch)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("NOT_YOUR_BRANCH"));

        given(customerService.update(any(), any(), anyLong(), any(), any(), any(), any()))
                .willThrow(new CustomerChangedException("changed"));
        mockMvc.perform(json(put("/api/customers/CUST-00010"),
                        "{\"version\":0,\"firstName\":\"A\",\"lastName\":\"B\",\"email\":\"a@b.co\"}")
                        .header("Authorization", bearer(branch)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CUSTOMER_CHANGED"));
    }

    @Test
    void money_isAStringWithTwoDecimalPlaces() throws Exception {
        given(branchService.list()).willReturn(List.of(new BranchService.BranchTotals(Fixtures.kingsbridge(), 15,
                new BigDecimal("1023839.27"))));
        mockMvc.perform(get("/api/branches").header("Authorization", bearer(lending)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].totalOnDeposit").value("1023839.27"));

        LoanApplication application = Fixtures.application("LA-00084", Fixtures.customer(10, "CUST-00010",
                Fixtures.kingsbridge()), ApplicationStage.SUBMITTED, "14250", "branch");
        given(applicationService.get(any(), any()))
                .willReturn(new ApplicationService.ApplicationView(application, List.of(), List.of()));
        mockMvc.perform(get("/api/applications/LA-00084").header("Authorization", bearer(lending)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestedAmount").value("14250.00"))
                .andExpect(jsonPath("$.agreedAmount").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void theSanctionsNoteAndTheNationalInsuranceNumber_areNeverSent() throws Exception {
        com.calderbridge.banking.onboarding.domain.Customer customer = Fixtures.customer(1, "CUST-00001",
                Fixtures.kingsbridge());
        customer.setSanctionsScreeningNote("PEP match confirmed");
        customer.setDateOfBirth(LocalDate.of(1958, 8, 17));
        given(customerService.get(any(), any())).willReturn(customer);
        String body = mockMvc.perform(get("/api/customers/CUST-00001").header("Authorization", bearer(lending)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasNationalInsuranceNumber").value(true))
                .andExpect(jsonPath("$.dateOfBirth").value("1958-08-17"))
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(body).doesNotContain("PEP").doesNotContain("sanctions")
                .doesNotContain("WZ171271B").doesNotContain("nationalInsuranceNumber\"");
    }
}
