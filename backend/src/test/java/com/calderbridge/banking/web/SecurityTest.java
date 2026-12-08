package com.calderbridge.banking.web;

import com.calderbridge.banking.lending.service.InFlightSummary;
import com.calderbridge.banking.lending.service.LendingRefusal;
import com.calderbridge.banking.onboarding.service.CustomerNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Who may call what. The server decides; the UI only follows. */
class SecurityTest extends WebSliceTest {

    private static final String MOVE = "{\"fromStage\":\"SUBMITTED\",\"toStage\":\"SCREENING\"}";
    private static final String EDIT = "{\"version\":1,\"requestedAmount\":\"5000.00\",\"termMonths\":36,\"purpose\":\"x\"}";
    private static final String NEW_APPLICATION =
            "{\"customerRef\":\"CUST-00010\",\"product\":\"PERSONAL_LOAN\",\"requestedAmount\":\"5000.00\",\"termMonths\":36,\"purpose\":\"x\"}";
    private static final String MY_APPLICATION =
            "{\"product\":\"PERSONAL_LOAN\",\"requestedAmount\":\"5000.00\",\"termMonths\":36,\"purpose\":\"x\"}";

    private static final String[] LENDING_ONLY_READS = {"/api/branches", "/api/branches/BR-0001", "/api/lending/in-flight"};
    private static final String[] STAFF_READS = {"/api/customers", "/api/customers/CUST-00010",
            "/api/customers/CUST-00010/notes", "/api/customers/CUST-00010/applications", "/api/applications",
            "/api/applications/LA-00084"};
    private static final String[] MY_READS = {"/api/my/profile", "/api/my/applications", "/api/my/applications/LA-00076"};

    @BeforeEach
    void servicesAnswer() {
        given(branchService.list()).willReturn(List.of());
        given(applicationService.inFlight()).willReturn(new InFlightSummary(Instant.EPOCH, List.of(), List.of(),
                new InFlightSummary.Line(null, null, 0, BigDecimal.ZERO, BigDecimal.ZERO)));
        given(customerService.list(any(), anyInt(), anyInt(), any(), any(), any())).willReturn(new PageImpl<>(List.of()));
        given(customerService.get(any(), any())).willThrow(new CustomerNotFoundException("CUST-00010"));
        given(applicationService.list(any(), anyInt(), anyInt(), any(), any(), any(), any())).willReturn(new PageImpl<>(List.of()));
        given(applicationService.get(any(), any())).willThrow(LendingRefusal.notFound("LA-00084"));
        given(applicationService.move(any(), any(), any(), any(), any(), any())).willThrow(LendingRefusal.notFound("LA-00084"));
        given(customerApplicationService.mine(any())).willReturn(List.of());
        given(customerApplicationService.mineOne(any(), any())).willThrow(LendingRefusal.notFound("LA-00076"));
        given(customerApplicationService.profile(any())).willThrow(LendingRefusal.noCustomerRecord());
        given(lookupService.lookup(any(), any())).willThrow(LendingRefusal.noMatch());
    }

    @Test
    void aVisitor_canLookUpAStatusAndLogIn_andNothingElse() throws Exception {
        mockMvc.perform(get("/api/status").param("reference", "LA-00076").param("dateOfBirth", "1990-04-12"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("APPLICATION_NOT_FOUND"));
        mockMvc.perform(json(post("/api/auth/login"), "{}")).andExpect(status().isBadRequest());

        for (String[] paths : List.of(LENDING_ONLY_READS, STAFF_READS, MY_READS, new String[] {"/api/auth/me"})) {
            for (String path : paths) {
                mockMvc.perform(get(path))
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
            }
        }
        mockMvc.perform(json(post("/api/applications"), NEW_APPLICATION)).andExpect(status().isUnauthorized());
    }

    @Test
    void aCustomer_reachesOnlyTheirOwnEndpoints() throws Exception {
        String token = bearer(customer);
        mockMvc.perform(get("/api/my/applications").header("Authorization", token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/my/profile").header("Authorization", token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NO_CUSTOMER_RECORD"));

        for (String[] paths : List.of(LENDING_ONLY_READS, STAFF_READS)) {
            for (String path : paths) {
                mockMvc.perform(get(path).header("Authorization", token))
                        .andExpect(status().isForbidden())
                        .andExpect(jsonPath("$.error").value("FORBIDDEN"));
            }
        }
        mockMvc.perform(json(post("/api/applications"), NEW_APPLICATION).header("Authorization", token))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(post("/api/applications/LA-00076/stage"), MOVE).header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void aBranch_reachesCustomersAndApplications_butNotLendingsScreens() throws Exception {
        String token = bearer(branch);
        mockMvc.perform(get("/api/customers").header("Authorization", token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/applications").header("Authorization", token)).andExpect(status().isOk());
        mockMvc.perform(json(post("/api/applications/LA-00084/stage"), MOVE).header("Authorization", token))
                .andExpect(status().isNotFound());

        for (String[] paths : List.of(LENDING_ONLY_READS, MY_READS)) {
            for (String path : paths) {
                mockMvc.perform(get(path).header("Authorization", token))
                        .andExpect(status().isForbidden())
                        .andExpect(jsonPath("$.error").value("FORBIDDEN"));
            }
        }
        mockMvc.perform(json(put("/api/applications/LA-00084"), EDIT).header("Authorization", token))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/applications/LA-00084/credit-check").header("Authorization", token))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(post("/api/my/applications"), MY_APPLICATION).header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void lending_reachEverythingButTheCustomersOwnEndpoints() throws Exception {
        String token = bearer(lending);
        mockMvc.perform(get("/api/branches").header("Authorization", token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/lending/in-flight").header("Authorization", token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/applications").header("Authorization", token)).andExpect(status().isOk());
        for (String path : MY_READS) {
            mockMvc.perform(get(path).header("Authorization", token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error").value("FORBIDDEN"));
        }
    }

    @Test
    void anUnlistedEndpoint_isDenied_evenToLending() throws Exception {
        String token = bearer(lending);
        mockMvc.perform(post("/api/branches").header("Authorization", token)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/users").header("Authorization", token)).andExpect(status().isForbidden());
    }

    @Test
    void anExpiredToken_orADisabledAccount_isUnauthenticated() throws Exception {
        String token = bearer(lending);
        clock.advance(Duration.ofHours(8).plusSeconds(1));
        mockMvc.perform(get("/api/applications").header("Authorization", token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

        clock.setNow(Instant.parse("2026-03-02T10:00:00Z"));
        String fresh = bearer(lending);
        user("lending", com.calderbridge.banking.auth.domain.UserRole.LENDING, null, false);
        mockMvc.perform(get("/api/applications").header("Authorization", fresh))
                .andExpect(status().isUnauthorized());

        given(users.findByUsername("lending")).willReturn(Optional.empty());
        mockMvc.perform(get("/api/applications").header("Authorization", fresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aChangedRole_takesEffectWithoutANewToken() throws Exception {
        String token = bearer(lending);
        user("lending", com.calderbridge.banking.auth.domain.UserRole.CUSTOMER, null, true);
        mockMvc.perform(get("/api/lending/in-flight").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void aStaleTokenSentWithALogin_doesNotStopTheLogin() throws Exception {
        String token = bearer(lending);
        clock.advance(Duration.ofHours(9));
        mockMvc.perform(json(post("/api/auth/login"), "{}").header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }
}
