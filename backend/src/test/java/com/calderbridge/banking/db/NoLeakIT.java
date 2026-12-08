package com.calderbridge.banking.db;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Over real HTTP, with real logins: the sanctions note and the National Insurance number are never sent; a branch
 * never sees a score or a name from Lending; a customer never sees a score, a band, a name or a reason; and nobody
 * outside can tell an application exists from a refusal.
 *
 * <p>CUST-00001 has a sanctions note (a PEP match) and the open application LA-00102. LA-00085 and LA-00086 are
 * Kingsbridge applications with credit checks; LA-00079 is a Kingsbridge application without one, which the development branch user can see.
 */
class NoLeakIT extends MySqlIntegrationTest {

    private String body(String path, String token) throws Exception {
        MvcResult result = call(get(path), token);
        assertThat(result.getResponse().getStatus()).as(path).isEqualTo(200);
        return result.getResponse().getContentAsString();
    }

    @Test
    void theSanctionsNote_andNationalInsuranceNumbers_areNeverSent() throws Exception {
        String lending = login("lending@gmail.com");
        for (String path : new String[] {"/api/customers/CUST-00001", "/api/customers?q=Applewhaite",
                "/api/customers/CUST-00001/applications", "/api/applications/LA-00102",
                "/api/customers/CUST-00001/notes", "/api/customers/CUST-00131"}) {
            assertThat(body(path, lending)).as(path)
                    .doesNotContain("PEP").doesNotContain("sanctions").doesNotContain("SAR")
                    .doesNotContain("AB100000A").doesNotContain("nationalInsuranceNumber\"");
        }
    }

    @Test
    void aBranch_seesTheBand_neverTheScore_andNoLendingNames() throws Exception {
        String branch = login("branch@gmail.com");
        for (String path : new String[] {"/api/applications/LA-00085", "/api/applications/LA-00086",
                "/api/applications/LA-00079", "/api/applications?size=100", "/api/customers/CUST-00019/applications"}) {
            assertThat(body(path, branch)).as(path)
                    .doesNotContain("\"score\"").doesNotContain("changedBy").doesNotContain("checkedBy")
                    .doesNotContain("submittedBy").doesNotContain("Eilidh").doesNotContain("Owen")
                    .doesNotContain("Sanjay").doesNotContain("Dev Lending").doesNotContain("\"version\"");
        }
        assertThat(body("/api/applications/LA-00085", branch)).contains("\"creditBand\":\"EXCELLENT\"");
    }

    @Test
    void aCustomer_seesNoScoreNoBandNoNamesAndNoReasons() throws Exception {
        String customer = login("customer@gmail.com");
        String list = body("/api/my/applications", customer);
        assertThat(list).contains("LA-00076").contains("LA-00021").doesNotContain("LA-00084");
        for (String path : new String[] {"/api/my/applications", "/api/my/applications/LA-00076",
                "/api/my/applications/LA-00021", "/api/my/applications/LA-00056"}) {
            assertThat(body(path, customer)).as(path)
                    .doesNotContain("score").doesNotContain("band").doesNotContain("Band")
                    .doesNotContain("reason").doesNotContain("changedBy").doesNotContain("Eilidh")
                    .doesNotContain("Owen").doesNotContain("Sanjay").doesNotContain("SCREENING")
                    .doesNotContain("UNDERWRITING").doesNotContain("PB184427C");
        }
    }

    @Test
    void thePublicLookup_answersTheSameForAWrongReferenceAndAWrongDateOfBirth() throws Exception {
        MvcResult right = call(get("/api/status?reference=LA-00076&dateOfBirth=1990-04-12"), null);
        assertThat(right.getResponse().getStatus()).isEqualTo(200);
        assertThat(right.getResponse().getContentAsString()).contains("\"status\":\"RECEIVED\"")
                .doesNotContain("Pemberton").doesNotContain("8000");

        MvcResult wrongDate = call(get("/api/status?reference=LA-00076&dateOfBirth=1990-04-13"), null);
        MvcResult noSuchRef = call(get("/api/status?reference=LA-09999&dateOfBirth=1990-04-12"), null);
        assertThat(wrongDate.getResponse().getStatus()).isEqualTo(404);
        assertThat(noSuchRef.getResponse().getStatus()).isEqualTo(404);
        assertThat(wrongDate.getResponse().getContentAsString())
                .isEqualTo(noSuchRef.getResponse().getContentAsString());
    }
}
