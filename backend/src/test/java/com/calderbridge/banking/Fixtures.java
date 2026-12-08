package com.calderbridge.banking;

import com.calderbridge.banking.auth.domain.UserRole;
import com.calderbridge.banking.auth.service.Actor;
import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.Channel;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.Product;
import com.calderbridge.banking.onboarding.domain.Branch;
import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import com.calderbridge.banking.onboarding.domain.Region;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Objects for the unit tests, with ids set as the database would set them. */
public final class Fixtures {

    public static final Instant SUBMITTED = Instant.parse("2026-02-10T09:30:00Z");

    private Fixtures() {
    }

    public static Branch branch(long id, String ref, String name) {
        Branch branch = new Branch(ref, name, name, Region.NORTH_WEST, "40-11-02", LocalDate.of(1974, 3, 11));
        ReflectionTestUtils.setField(branch, "id", id);
        return branch;
    }

    public static Branch kingsbridge() {
        return branch(1, "BR-0001", "Kingsbridge");
    }

    public static Branch marsdenGate() {
        return branch(4, "BR-0004", "Marsden Gate");
    }

    /** An ACTIVE customer with a National Insurance number. */
    public static Customer customer(long id, String ref, Branch branch) {
        Customer customer = new Customer(ref, branch, "Jocasta", "Cadwallader", "jocasta@example.co.uk");
        ReflectionTestUtils.setField(customer, "id", id);
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setNationalInsuranceNumber("WZ171271B");
        customer.setDateOfBirth(LocalDate.of(1971, 3, 16));
        return customer;
    }

    /** A personal loan for {@code amount}, over 36 months, at {@code stage}, submitted by {@code createdBy}. */
    public static LoanApplication application(String ref, Customer customer, ApplicationStage stage, String amount,
                                              String createdBy) {
        LoanApplication application = new LoanApplication(ref, customer, Product.PERSONAL_LOAN, new BigDecimal(amount),
                36, "Consolidating two credit cards", Channel.BRANCH, createdBy, SUBMITTED);
        ReflectionTestUtils.setField(application, "id", (long) Math.abs(ref.hashCode()));
        application.setStage(stage);
        return application;
    }

    public static Actor lending() {
        return new Actor("lending", "lending@gmail.com", "Dev Lending Officer", UserRole.LENDING, null, null, null, false);
    }

    public static Actor manager() {
        return new Actor("manager", "manager@gmail.com", "Dev Credit Manager", UserRole.LENDING, null, null, null, true);
    }

    public static Actor branchUser(Branch branch) {
        return new Actor("branch", "branch@gmail.com", "Dev Branch", UserRole.BRANCH, branch.getId(),
                branch.getBranchRef(), branch.getName(), false);
    }

    public static Actor customerActor(String email) {
        return new Actor("customer", email, "Carys Pemberton", UserRole.CUSTOMER, null, null, null, false);
    }
}
