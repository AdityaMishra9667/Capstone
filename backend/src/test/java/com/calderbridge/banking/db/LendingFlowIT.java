package com.calderbridge.banking.db;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * The workflow over real HTTP, real logins and the real database. Refusals are tried on the seeded live
 * applications (they change nothing); anything that succeeds is done on an application the test creates and then
 * closes, so the seeded figures are left as they were.
 */
class LendingFlowIT extends MySqlIntegrationTest {

    private static final String MOVE = "{\"fromStage\":\"%s\",\"toStage\":\"%s\"%s}";

    private MvcResult move(String ref, String from, String to, String extra, String token) throws Exception {
        return call(withJson(post("/api/applications/" + ref + "/stage"), MOVE.formatted(from, to, extra)), token);
    }

    private String error(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString()).get("error").asText();
    }

    /** A customer with no open applications, in a given status. */
    private String freeCustomer(String status) {
        return jdbc.queryForObject("""
                select c.customer_ref from customer c
                where c.status = ? and c.national_insurance_number is not null
                  and not exists (select 1 from loan_application a where a.customer_id = c.id
                                  and a.stage in ('SUBMITTED','SCREENING','UNDERWRITING','APPROVED'))
                order by c.id limit 1
                """, String.class, status);
    }

    @Test
    void theFourEyesRule_andTheApprovalLimit_onTheSeededApplications() throws Exception {
        String lending = login("lending@gmail.com");
        // LA-00082: lending@ moved it into underwriting, so lending@ cannot approve it.
        MvcResult self = move("LA-00082", "UNDERWRITING", "APPROVED", ",\"agreedAmount\":\"18000.00\"", lending);
        assertThat(self.getResponse().getStatus()).isEqualTo(403);
        assertThat(error(self)).isEqualTo("SELF_APPROVAL");
        // LA-00083: £95,000 agreed, over an officer's £50,000.
        MvcResult limit = move("LA-00083", "UNDERWRITING", "APPROVED", "", lending);
        assertThat(limit.getResponse().getStatus()).isEqualTo(403);
        assertThat(error(limit)).isEqualTo("APPROVAL_LIMIT_EXCEEDED");
        // LA-00081: no credit check yet.
        MvcResult noCheck = move("LA-00081", "SCREENING", "UNDERWRITING", "", lending);
        assertThat(error(noCheck)).isEqualTo("CREDIT_CHECK_REQUIRED");
        // Nothing moved.
        assertThat(jdbc.queryForObject("select stage from loan_application where application_ref = 'LA-00082'",
                String.class)).isEqualTo("UNDERWRITING");
    }

    @Test
    void theBureau_whenItIsDown_andWhenThereIsNoNumberToAsk() throws Exception {
        String lending = login("lending@gmail.com");
        MvcResult down = call(post("/api/applications/LA-00078/credit-check"), lending);
        assertThat(down.getResponse().getStatus()).isEqualTo(503);
        assertThat(down.getResponse().getHeader("Retry-After")).isEqualTo("60");
        assertThat(error(down)).isEqualTo("BUREAU_UNAVAILABLE");

        MvcResult noNi = call(post("/api/applications/LA-00079/credit-check"), lending);
        assertThat(noNi.getResponse().getStatus()).isEqualTo(409);
        assertThat(error(noNi)).isEqualTo("NO_NI_NUMBER");

        assertThat(jdbc.queryForObject("select count(*) from credit_check c join loan_application a on a.id = "
                + "c.application_id where a.application_ref in ('LA-00078', 'LA-00079')", Integer.class)).isZero();
    }

    /** From submission to payout, on a new application. Leaves it DISBURSED. */
    @Test
    void anApplication_fromSubmissionToPayout() throws Exception {
        String lending = login("lending@gmail.com");
        String manager = login("manager@gmail.com");
        String customerRef = freeCustomer("DORMANT");

        JsonNode created = ok(withJson(post("/api/applications"), """
                {"customerRef":"%s","product":"SMALL_BUSINESS","requestedAmount":"60000.00","termMonths":60,
                 "purpose":"Fitting out a new salon"}""".formatted(customerRef)), lending);
        String ref = created.get("applicationRef").asText();
        assertThat(created.get("stage").asText()).isEqualTo("SUBMITTED");
        assertThat(created.get("submittedBy").asText()).isEqualTo("Dev Lending Officer");

        ok(withJson(post("/api/applications/" + ref + "/stage"), MOVE.formatted("SUBMITTED", "SCREENING", "")), lending);
        JsonNode checked = ok(post("/api/applications/" + ref + "/credit-check"), lending);
        assertThat(checked.get("creditChecks").get(0).get("score").asInt()).isBetween(300, 900);
        ok(withJson(post("/api/applications/" + ref + "/stage"), MOVE.formatted("SCREENING", "UNDERWRITING", "")), lending);

        // lending@ submitted it, and is an officer: refused twice over; the four-eyes rule is reported first.
        assertThat(error(move(ref, "UNDERWRITING", "APPROVED", ",\"agreedAmount\":\"55000.00\"", lending)))
                .isEqualTo("SELF_APPROVAL");
        JsonNode approved = ok(withJson(post("/api/applications/" + ref + "/stage"),
                MOVE.formatted("UNDERWRITING", "APPROVED", ",\"agreedAmount\":\"55000.00\"")), manager);
        assertThat(approved.get("agreedAmount").asText()).isEqualTo("55000.00");

        JsonNode paid = ok(withJson(post("/api/applications/" + ref + "/stage"),
                MOVE.formatted("APPROVED", "DISBURSED", "")), manager);
        assertThat(paid.get("disbursedOn").asText()).isEqualTo(LocalDate.now(ZoneId.of("Europe/London")).toString());
        assertThat(jdbc.queryForObject("select status from customer where customer_ref = ?", String.class, customerRef))
                .isEqualTo("ACTIVE");
        assertThat(paid.get("history").size()).isEqualTo(5);

        assertThat(error(move(ref, "DISBURSED", "APPROVED", ",\"reason\":\"x\"", manager))).isEqualTo("APPLICATION_CLOSED");
    }

    /** Two people moving one application at once: one wins, the other is told it has moved. Leaves it WITHDRAWN. */
    @Test
    void twoMovesAtOnce_oneWins_theOtherIsStale() throws Exception {
        String lending = login("lending@gmail.com");
        String manager = login("manager@gmail.com");
        String ref = ok(withJson(post("/api/applications"), """
                {"customerRef":"%s","product":"CAR_LOAN","requestedAmount":"9000.00","termMonths":36,
                 "purpose":"A used car"}""".formatted(freeCustomer("ACTIVE"))), lending).get("applicationRef").asText();

        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> both = new ArrayList<>();
        for (String token : new String[] {lending, manager}) {
            both.add(() -> {
                start.await();
                return move(ref, "SUBMITTED", "SCREENING", "", token).getResponse().getStatus();
            });
        }
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (Callable<Integer> task : both) {
                results.add(pool.submit(task));
            }
            start.countDown();
            List<Integer> statuses = List.of(results.get(0).get(), results.get(1).get());
            assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        } finally {
            pool.shutdown();
        }
        assertThat(jdbc.queryForObject("select count(*) from application_stage_change s join loan_application a "
                + "on a.id = s.application_id where a.application_ref = ? and s.to_stage = 'SCREENING'",
                Integer.class, ref)).isEqualTo(1);
        assertThat(error(move(ref, "SUBMITTED", "SCREENING", "", lending))).isEqualTo("STALE_STAGE");

        // An edit from an old version is refused too.
        MvcResult stale = call(withJson(put("/api/applications/" + ref),
                "{\"version\":0,\"requestedAmount\":\"8000.00\",\"termMonths\":36,\"purpose\":\"A used car\"}"), lending);
        assertThat(error(stale)).isEqualTo("APPLICATION_CHANGED");

        ok(withJson(post("/api/applications/" + ref + "/stage"),
                MOVE.formatted("SCREENING", "WITHDRAWN", ",\"reason\":\"Test finished\"")), lending);
    }

    @Test
    void theStageHistory_cannotBeChangedOrDeleted() {
        assertThatThrownBy(() -> jdbc.update("update application_stage_change set reason = 'edited' where id = 1"))
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbc.update("delete from application_stage_change where id = 1"))
                .hasMessageContaining("append-only");
    }

    @Test
    void aBranch_seesItsOwnBranch_andMayOnlyWithdraw() throws Exception {
        String branch = login("branch@gmail.com");
        assertThat(call(get("/api/applications/LA-00080"), branch).getResponse().getStatus()).isEqualTo(403);
        assertThat(error(call(get("/api/applications/LA-00080"), branch))).isEqualTo("NOT_YOUR_BRANCH");
        assertThat(error(move("LA-00084", "SUBMITTED", "SCREENING", "", branch))).isEqualTo("LENDING_ONLY");

        JsonNode page = ok(get("/api/applications?size=100"), branch);
        page.get("items").forEach(item -> assertThat(item.get("branchRef").asText()).isEqualTo("BR-0001"));
        assertThat(error(call(get("/api/customers?branchRef=BR-0004"), branch))).isEqualTo("NOT_YOUR_BRANCH");
    }

    /** The development customer applies online, is refused a second of the same kind, and withdraws. */
    @Test
    void aCustomer_appliesOnline_andWithdraws() throws Exception {
        String customer = login("customer@gmail.com");
        assertThat(ok(get("/api/my/profile"), customer).get("customerRef").asText()).isEqualTo("CUST-00151");

        MvcResult duplicate = call(withJson(post("/api/my/applications"),
                "{\"product\":\"PERSONAL_LOAN\",\"requestedAmount\":\"3000.00\",\"termMonths\":24,\"purpose\":\"x\"}"), customer);
        assertThat(duplicate.getResponse().getStatus()).isEqualTo(409);
        assertThat(error(duplicate)).isEqualTo("DUPLICATE_APPLICATION");

        JsonNode applied = ok(withJson(post("/api/my/applications"),
                "{\"product\":\"CAR_LOAN\",\"requestedAmount\":\"7500.00\",\"termMonths\":36,\"purpose\":\"A small car\"}"),
                customer);
        assertThat(applied.get("status").asText()).isEqualTo("RECEIVED");
        assertThat(applied.get("canWithdraw").asBoolean()).isTrue();
        String ref = applied.get("applicationRef").asText();

        JsonNode withdrawn = ok(withJson(post("/api/my/applications/" + ref + "/withdraw"), "{}"), customer);
        assertThat(withdrawn.get("status").asText()).isEqualTo("WITHDRAWN");
        assertThat(error(call(withJson(post("/api/my/applications/" + ref + "/withdraw"), "{}"), customer)))
                .isEqualTo("CANNOT_WITHDRAW");

        assertThat(error(call(get("/api/my/applications/LA-00084"), customer))).isEqualTo("APPLICATION_NOT_FOUND");
    }

    @Test
    void aNewCustomer_withNoCustomerRecord_canRegister_butNotApply() throws Exception {
        JsonNode registered = ok(withJson(post("/api/auth/register"),
                "{\"username\":\"newperson\",\"email\":\"new.person@example.com\",\"displayName\":\"New Person\","
                        + "\"password\":\"long-enough-1\"}"), null);
        String token = "Bearer " + registered.get("token").asText();
        assertThat(registered.get("user").get("role").asText()).isEqualTo("CUSTOMER");
        assertThat(ok(get("/api/my/applications"), token).size()).isZero();
        assertThat(error(call(get("/api/my/profile"), token))).isEqualTo("NO_CUSTOMER_RECORD");
    }
}
