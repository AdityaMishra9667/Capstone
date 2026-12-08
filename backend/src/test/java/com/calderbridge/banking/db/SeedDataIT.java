package com.calderbridge.banking.db;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** The seed data builds, and the figures the README and the mentor guide quote come out of it. */
class SeedDataIT extends MySqlIntegrationTest {

    @Test
    void theSeedHasWhatTheReadmeSays() {
        assertThat(jdbc.queryForObject("select count(*) from branch", Integer.class)).isEqualTo(18);
        assertThat(jdbc.queryForObject("select count(*) from customer where customer_ref <= 'CUST-00152'", Integer.class))
                .isEqualTo(152);
        assertThat(jdbc.queryForObject("select count(*) from customer_note where created_by is null", Integer.class))
                .isEqualTo(240);
        assertThat(jdbc.queryForObject("select count(*) from loan_application where application_ref <= 'LA-00102'",
                Integer.class)).isEqualTo(102);
        assertThat(jdbc.queryForObject("select count(*) from loan_application where application_ref <= 'LA-00075' "
                + "and stage in ('DISBURSED', 'DECLINED', 'WITHDRAWN')", Integer.class)).isEqualTo(75);
        assertThat(jdbc.queryForObject("select count(*) from app_user where password_hash like '$2a$%' and email in "
                + "('lending@gmail.com', 'manager@gmail.com', 'branch@gmail.com', 'customer@gmail.com')", Integer.class))
                .isEqualTo(4);
    }

    @Test
    void theFourDevelopmentUsers_canLogIn() throws Exception {
        for (String email : new String[] {"lending@gmail.com", "manager@gmail.com", "branch@gmail.com",
                "customer@gmail.com"}) {
            assertThat(login(email)).startsWith("Bearer ");
        }
        JsonNode me = ok(get("/api/auth/me"), login("lending@gmail.com"));
        assertThat(me.get("approvalLimit").asText()).isEqualTo("50000.00");
        assertThat(ok(get("/api/auth/me"), login("manager@gmail.com")).has("approvalLimit")).isFalse();
        assertThat(ok(get("/api/auth/me"), login("branch@gmail.com")).get("branchRef").asText()).isEqualTo("BR-0001");
    }

    /** The seeded in-flight figures: 27 applications, £519,500.00 (£552,000.00 requested). */
    @Test
    void theInFlightFigures_areTheSeeded_onesSummedInTheDatabase() throws Exception {
        JsonNode inFlight = ok(get("/api/lending/in-flight"), login("lending@gmail.com"));
        assertThat(inFlight.get("total").get("count").asInt()).isEqualTo(27);
        assertThat(inFlight.get("total").get("value").asText()).isEqualTo("519500.00");
        assertThat(inFlight.get("total").get("requested").asText()).isEqualTo("552000.00");

        Map<String, String> byStage = new HashMap<>();
        inFlight.get("byStage").forEach(line -> byStage.put(line.get("stage").asText(),
                line.get("count").asInt() + "/" + line.get("value").asText()));
        assertThat(byStage).containsEntry("SUBMITTED", "8/170750.00").containsEntry("SCREENING", "9/102000.00")
                .containsEntry("UNDERWRITING", "6/158250.00").containsEntry("APPROVED", "4/88500.00");

        Map<String, String> byProduct = new HashMap<>();
        inFlight.get("byProduct").forEach(line -> byProduct.put(line.get("product").asText(),
                line.get("count").asInt() + "/" + line.get("value").asText()));
        assertThat(byProduct).containsEntry("PERSONAL_LOAN", "10/71750.00").containsEntry("CAR_LOAN", "8/99500.00")
                .containsEntry("HOME_IMPROVEMENT", "7/174500.00").containsEntry("SMALL_BUSINESS", "2/173750.00");
    }

    /**
     * ONB-309. Every branch total on the API is the database's DECIMAL sum, to the penny. The five large books are
     * the ones a float used to get wrong.
     */
    @Test
    void everyBranchTotal_isExact() throws Exception {
        Map<String, BigDecimal> sums = new HashMap<>();
        jdbc.query("select b.branch_ref, sum(c.opening_deposit) from customer c join branch b on b.id = c.branch_id "
                + "group by b.branch_ref", row -> {
            sums.put(row.getString(1), row.getBigDecimal(2));
        });
        JsonNode branches = ok(get("/api/branches"), login("lending@gmail.com"));
        assertThat(branches.size()).isEqualTo(18);
        Map<String, String> api = new HashMap<>();
        branches.forEach(branch -> api.put(branch.get("branchRef").asText(), branch.get("totalOnDeposit").asText()));
        sums.forEach((ref, sum) -> assertThat(api.get(ref)).as(ref).isEqualTo(sum.toPlainString()));

        assertThat(api).containsEntry("BR-0001", "1023839.27")   // Kingsbridge, with CUST-00152 (£18,250.00)
                .containsEntry("BR-0008", "910701.92")           // Ardgowan Street
                .containsEntry("BR-0015", "803670.37");          // Strathallan Place
    }
}
