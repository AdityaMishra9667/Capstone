package com.calderbridge.banking.lending;

import com.calderbridge.banking.Fixtures;
import com.calderbridge.banking.config.MoneyJson;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.CreditCheck;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.StageChange;
import com.calderbridge.banking.lending.service.ApplicationService;
import com.calderbridge.banking.lending.web.dto.MyApplicationDetailResponse;
import com.calderbridge.banking.lending.web.mapper.ApplicationMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** What each audience is sent. A field one must not see is absent, not null. */
class ApplicationMapperTest {

    private final ApplicationMapper mapper = new ApplicationMapper();
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .registerModule(new SimpleModule().addSerializer(BigDecimal.class, new MoneyJson()))
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private ApplicationService.ApplicationView view(ApplicationStage stage, String... path) {
        LoanApplication application = Fixtures.application("LA-00087", Fixtures.customer(20, "CUST-00020",
                Fixtures.kingsbridge()), stage, "12000.00", "branch");
        application.setAgreedAmount(new BigDecimal("10000.00"));
        List<StageChange> history = new java.util.ArrayList<>();
        Instant at = Instant.parse("2026-01-05T10:00:00Z");
        ApplicationStage previous = null;
        for (String step : path) {
            ApplicationStage next = ApplicationStage.valueOf(step);
            history.add(new StageChange(application, previous, next,
                    previous == ApplicationStage.UNDERWRITING && next == ApplicationStage.SCREENING
                            ? "Payslips do not match the declared income." : null, "eilidh.mackay", at));
            at = at.plusSeconds(86_400);
            previous = next;
        }
        CreditCheck check = new CreditCheck(application, 882, "NGC-000001-0001", "eilidh.mackay", at);
        return new ApplicationService.ApplicationView(application, history, List.of(check));
    }

    @Test
    void theCustomersJourney_mergesScreeningAndUnderwriting_andHidesAStepBack() {
        MyApplicationDetailResponse detail = mapper.toMyDetail(view(ApplicationStage.APPROVED,
                "SUBMITTED", "SCREENING", "UNDERWRITING", "SCREENING", "UNDERWRITING", "APPROVED"));
        assertThat(detail.getJourney()).extracting("status").containsExactly("RECEIVED", "IN_REVIEW", "APPROVED");
        assertThat(detail.getStatus()).isEqualTo("APPROVED");
        assertThat(detail.getMessage()).contains("approved");
    }

    @Test
    void aCustomerIsToldTheAgreedAmount_onlyOnceTheLoanIsApproved() throws Exception {
        String underwriting = json.writeValueAsString(mapper.toMyDetail(view(ApplicationStage.UNDERWRITING,
                "SUBMITTED", "SCREENING", "UNDERWRITING")));
        assertThat(underwriting).doesNotContain("agreedAmount").doesNotContain("10000.00");

        String approved = json.writeValueAsString(mapper.toMyDetail(view(ApplicationStage.APPROVED,
                "SUBMITTED", "SCREENING", "UNDERWRITING", "APPROVED")));
        assertThat(approved).contains("\"agreedAmount\":\"10000.00\"");
    }

    @Test
    void theCustomerView_hasNoScoreNoBandNoNamesAndNoReasons() throws Exception {
        String body = json.writeValueAsString(mapper.toMyDetail(view(ApplicationStage.SCREENING,
                "SUBMITTED", "SCREENING", "UNDERWRITING", "SCREENING")));
        assertThat(body).doesNotContain("882").doesNotContain("score").doesNotContain("band")
                .doesNotContain("eilidh").doesNotContain("Payslips").doesNotContain("reason")
                .doesNotContain("UNDERWRITING").doesNotContain("SCREENING");
    }

    @Test
    void theBranchView_hasTheBandButNotTheScore_andNoNames() throws Exception {
        String body = json.writeValueAsString(mapper.toBranchDetail(view(ApplicationStage.SCREENING,
                "SUBMITTED", "SCREENING")));
        assertThat(body).contains("\"creditBand\":\"EXCELLENT\"")
                .doesNotContain("882").doesNotContain("\"score\"").doesNotContain("eilidh")
                .doesNotContain("changedBy").doesNotContain("checkedBy").doesNotContain("submittedBy")
                .doesNotContain("version");
    }

    @Test
    void theLendingView_hasEverything_withNamesNotUsernames() throws Exception {
        String body = json.writeValueAsString(mapper.toLendingDetail(view(ApplicationStage.SCREENING,
                "SUBMITTED", "SCREENING"), Map.of("eilidh.mackay", "Eilidh Mackay", "branch", "Dev Branch")));
        assertThat(body).contains("\"score\":882").contains("\"changedBy\":\"Eilidh Mackay\"")
                .contains("\"submittedBy\":\"Dev Branch\"").contains("\"requestedAmount\":\"12000.00\"")
                .contains("\"version\":0");
    }

    @Test
    void thePublicLookup_saysOnlyTheStatus() throws Exception {
        String body = json.writeValueAsString(mapper.toLookup(view(ApplicationStage.UNDERWRITING,
                "SUBMITTED", "SCREENING", "UNDERWRITING").application()));
        assertThat(body).contains("\"status\":\"IN_REVIEW\"").doesNotContain("12000").doesNotContain("Cadwallader")
                .doesNotContain("CUST-");
    }
}
