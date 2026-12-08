package com.calderbridge.banking.web;

import com.calderbridge.banking.Fixtures;
import com.calderbridge.banking.auth.MutableClock;
import com.calderbridge.banking.auth.SecurityTestSupport;
import com.calderbridge.banking.auth.domain.AppUser;
import com.calderbridge.banking.auth.domain.UserRole;
import com.calderbridge.banking.auth.repository.AppUserRepository;
import com.calderbridge.banking.auth.service.AuthService;
import com.calderbridge.banking.auth.service.CurrentActor;
import com.calderbridge.banking.auth.service.JwtService;
import com.calderbridge.banking.auth.service.UserNames;
import com.calderbridge.banking.auth.web.AuthController;
import com.calderbridge.banking.config.MoneyJson;
import com.calderbridge.banking.lending.service.ApplicationService;
import com.calderbridge.banking.lending.service.CustomerApplicationService;
import com.calderbridge.banking.lending.service.StatusLookupService;
import com.calderbridge.banking.lending.web.ApplicationController;
import com.calderbridge.banking.lending.web.MyApplicationController;
import com.calderbridge.banking.lending.web.StatusController;
import com.calderbridge.banking.lending.web.mapper.ApplicationMapper;
import com.calderbridge.banking.onboarding.domain.Branch;
import com.calderbridge.banking.onboarding.service.BranchService;
import com.calderbridge.banking.onboarding.service.CustomerNoteService;
import com.calderbridge.banking.onboarding.service.CustomerService;
import com.calderbridge.banking.onboarding.web.BranchController;
import com.calderbridge.banking.onboarding.web.CustomerController;
import com.calderbridge.banking.onboarding.web.CustomerNoteController;
import com.calderbridge.banking.onboarding.web.mapper.BranchMapper;
import com.calderbridge.banking.onboarding.web.mapper.CustomerMapper;
import com.calderbridge.banking.onboarding.web.mapper.CustomerNoteMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

/**
 * Every controller with the real security rules, error handlers, mappers and money serialiser, and the services
 * mocked. The clock is the one the token code uses, so a test can move it past a token's expiry.
 */
@WebMvcTest(controllers = {AuthController.class, BranchController.class, CustomerController.class,
        CustomerNoteController.class, ApplicationController.class, MyApplicationController.class,
        StatusController.class},
        properties = SecurityTestSupport.SECRET_PROPERTY)
@Import({SecurityTestSupport.class, CurrentActor.class, BranchMapper.class, CustomerMapper.class,
        CustomerNoteMapper.class, ApplicationMapper.class, MoneyJson.class})
abstract class WebSliceTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JwtService jwtService;

    @Autowired
    protected MutableClock clock;

    @MockitoBean
    protected AppUserRepository users;

    @MockitoBean
    protected UserNames userNames;

    @MockitoBean
    protected AuthService authService;

    @MockitoBean
    protected BranchService branchService;

    @MockitoBean
    protected CustomerService customerService;

    @MockitoBean
    protected CustomerNoteService noteService;

    @MockitoBean
    protected ApplicationService applicationService;

    @MockitoBean
    protected CustomerApplicationService customerApplicationService;

    @MockitoBean
    protected StatusLookupService lookupService;

    protected AppUser lending;
    protected AppUser branch;
    protected AppUser customer;

    @BeforeEach
    void usersExist() {
        clock.setNow(Instant.parse("2026-03-02T10:00:00Z"));
        lending = user("lending", UserRole.LENDING, null, true);
        branch = user("branch", UserRole.BRANCH, Fixtures.kingsbridge(), true);
        customer = user("customer", UserRole.CUSTOMER, null, true);
        given(userNames.of(any())).willReturn(Map.of());
    }

    protected AppUser user(String username, UserRole role, Branch at, boolean enabled) {
        AppUser user = new AppUser(username, username + "@gmail.com", "hash", "Dev " + username, role, at, false,
                enabled, Instant.EPOCH);
        ReflectionTestUtils.setField(user, "id", (long) username.length());
        given(users.findByUsername(username)).willReturn(Optional.of(user));
        return user;
    }

    protected String bearer(AppUser user) {
        return "Bearer " + jwtService.issue(user).token();
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
