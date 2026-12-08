package com.calderbridge.banking.db;

import com.calderbridge.banking.auth.SecurityTestSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole application on a real MySQL, for what mocks cannot show: the seed data, row locks, triggers and the SQL
 * of the queries. It uses the local MySQL server in its own database, {@code calderbridge_bank_test}, rebuilt from
 * the real migrations once per run; the tests are skipped when that database cannot be created.
 *
 * <p>The seed is shared by every test in the run. A test that changes data never changes a seeded open
 * application: it creates its own, and leaves it closed, so the in-flight figures stay as seeded.
 */
@SpringBootTest(properties = {SecurityTestSupport.SECRET_PROPERTY,
        "calderbridge.bureau.slow-delay=0s", "calderbridge.bureau.unavailable-delay=0s"})
@AutoConfigureMockMvc
abstract class MySqlIntegrationTest {

    private static boolean databaseReady;

    @BeforeAll
    static synchronized void prepareDatabase() {
        if (!databaseReady) {
            TestDatabase.recreateOrSkip(TestDatabase.APPLICATION_DB);
            databaseReady = true;
        }
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> TestDatabase.url(TestDatabase.APPLICATION_DB));
        registry.add("spring.datasource.username", TestDatabase::username);
        registry.add("spring.datasource.password", TestDatabase::password);
    }

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper json;

    protected String login(String email) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"pass@123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(response).get("token").asText();
    }

    /** Performs the request as {@code token} (null for a visitor) and returns the response. */
    protected MvcResult call(MockHttpServletRequestBuilder request, String token) throws Exception {
        if (token != null) {
            request.header("Authorization", token);
        }
        return mockMvc.perform(request).andReturn();
    }

    protected JsonNode ok(MockHttpServletRequestBuilder request, String token) throws Exception {
        MvcResult result = call(request, token);
        if (result.getResponse().getStatus() / 100 != 2) {
            throw new AssertionError("Expected 2xx but was " + result.getResponse().getStatus() + ": "
                    + result.getResponse().getContentAsString());
        }
        return json.readTree(result.getResponse().getContentAsString());
    }

    protected static MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
