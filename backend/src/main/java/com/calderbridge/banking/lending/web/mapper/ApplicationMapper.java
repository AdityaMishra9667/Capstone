package com.calderbridge.banking.lending.web.mapper;

import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.CreditCheck;
import com.calderbridge.banking.lending.domain.CustomerStatusView;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.StageChange;
import com.calderbridge.banking.lending.service.ApplicationService;
import com.calderbridge.banking.lending.service.InFlightSummary;
import com.calderbridge.banking.lending.service.StagePolicy;
import com.calderbridge.banking.lending.web.dto.ApplicationDetailResponse;
import com.calderbridge.banking.lending.web.dto.ApplicationSummaryResponse;
import com.calderbridge.banking.lending.web.dto.BranchApplicationDetailResponse;
import com.calderbridge.banking.lending.web.dto.BranchStageChangeResponse;
import com.calderbridge.banking.lending.web.dto.CreditCheckResponse;
import com.calderbridge.banking.lending.web.dto.InFlightLineResponse;
import com.calderbridge.banking.lending.web.dto.InFlightResponse;
import com.calderbridge.banking.lending.web.dto.JourneyStepResponse;
import com.calderbridge.banking.lending.web.dto.MyApplicationDetailResponse;
import com.calderbridge.banking.lending.web.dto.MyApplicationSummaryResponse;
import com.calderbridge.banking.lending.web.dto.StageChangeResponse;
import com.calderbridge.banking.lending.web.dto.StatusLookupResponse;
import com.calderbridge.banking.onboarding.domain.Customer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Hand-written, field by field, one method per audience. A field a branch, a customer or the public must not see is
 * left out of their response, not set to null: a new field goes into each view deliberately or not at all.
 */
@Component
public class ApplicationMapper {

    // ------------------------------------------------------------------ staff

    public ApplicationSummaryResponse toSummary(LoanApplication application) {
        Customer customer = application.getCustomer();
        ApplicationSummaryResponse response = new ApplicationSummaryResponse();
        response.setApplicationRef(application.getApplicationRef());
        response.setCustomerRef(customer.getCustomerRef());
        response.setCustomerName(name(customer));
        response.setBranchRef(customer.getBranch().getBranchRef());
        response.setBranchName(customer.getBranch().getName());
        response.setProduct(application.getProduct().name());
        response.setRequestedAmount(application.getRequestedAmount());
        response.setAgreedAmount(application.getAgreedAmount());
        response.setTermMonths(application.getTermMonths());
        response.setStage(application.getStage().name());
        response.setChannel(application.getChannel().name());
        response.setSubmittedAt(application.getSubmittedAt());
        response.setUpdatedAt(application.getUpdatedAt());
        return response;
    }

    public List<ApplicationSummaryResponse> toSummaries(List<LoanApplication> applications) {
        List<ApplicationSummaryResponse> rows = new ArrayList<>(applications.size());
        for (LoanApplication application : applications) {
            rows.add(toSummary(application));
        }
        return rows;
    }

    /** For the Lending team. {@code names} turns recorded usernames into people's names. */
    public ApplicationDetailResponse toLendingDetail(ApplicationService.ApplicationView view, Map<String, String> names) {
        LoanApplication application = view.application();
        Customer customer = application.getCustomer();
        ApplicationDetailResponse response = new ApplicationDetailResponse();
        response.setApplicationRef(application.getApplicationRef());
        response.setCustomerRef(customer.getCustomerRef());
        response.setCustomerName(name(customer));
        response.setBranchRef(customer.getBranch().getBranchRef());
        response.setBranchName(customer.getBranch().getName());
        response.setCustomerHasNationalInsuranceNumber(hasNi(customer));
        response.setProduct(application.getProduct().name());
        response.setRequestedAmount(application.getRequestedAmount());
        response.setAgreedAmount(application.getAgreedAmount());
        response.setTermMonths(application.getTermMonths());
        response.setPurpose(application.getPurpose());
        response.setStage(application.getStage().name());
        response.setChannel(application.getChannel().name());
        response.setSubmittedAt(application.getSubmittedAt());
        response.setSubmittedBy(names.getOrDefault(application.getCreatedBy(), application.getCreatedBy()));
        response.setUpdatedAt(application.getUpdatedAt());
        response.setDisbursedOn(application.getDisbursedOn());
        response.setVersion(application.getVersion());

        List<CreditCheckResponse> checks = new ArrayList<>();
        for (CreditCheck check : view.creditChecks()) {
            CreditCheckResponse row = new CreditCheckResponse();
            row.setScore(check.getScore());
            row.setBand(check.getBand().name());
            row.setBureauReference(check.getBureauReference());
            row.setCheckedAt(check.getCheckedAt());
            row.setCheckedBy(names.getOrDefault(check.getCheckedBy(), check.getCheckedBy()));
            checks.add(row);
        }
        response.setCreditChecks(checks);

        List<StageChangeResponse> history = new ArrayList<>();
        for (StageChange change : view.history()) {
            StageChangeResponse row = new StageChangeResponse();
            row.setFromStage(change.getFromStage() == null ? null : change.getFromStage().name());
            row.setToStage(change.getToStage().name());
            row.setReason(change.getReason());
            row.setChangedAt(change.getChangedAt());
            row.setChangedBy(names.getOrDefault(change.getChangedBy(), change.getChangedBy()));
            history.add(row);
        }
        response.setHistory(history);
        return response;
    }

    /** For a branch: the band and not the score; the history and its reasons, without names. */
    public BranchApplicationDetailResponse toBranchDetail(ApplicationService.ApplicationView view) {
        LoanApplication application = view.application();
        Customer customer = application.getCustomer();
        BranchApplicationDetailResponse response = new BranchApplicationDetailResponse();
        response.setApplicationRef(application.getApplicationRef());
        response.setCustomerRef(customer.getCustomerRef());
        response.setCustomerName(name(customer));
        response.setBranchRef(customer.getBranch().getBranchRef());
        response.setBranchName(customer.getBranch().getName());
        response.setCustomerHasNationalInsuranceNumber(hasNi(customer));
        response.setProduct(application.getProduct().name());
        response.setRequestedAmount(application.getRequestedAmount());
        response.setAgreedAmount(application.getAgreedAmount());
        response.setTermMonths(application.getTermMonths());
        response.setPurpose(application.getPurpose());
        response.setStage(application.getStage().name());
        response.setChannel(application.getChannel().name());
        response.setSubmittedAt(application.getSubmittedAt());
        response.setUpdatedAt(application.getUpdatedAt());
        response.setDisbursedOn(application.getDisbursedOn());
        if (!view.creditChecks().isEmpty()) {
            CreditCheck latest = view.creditChecks().get(0);
            response.setCreditBand(latest.getBand().name());
            response.setCreditCheckedAt(latest.getCheckedAt());
        }
        List<BranchStageChangeResponse> history = new ArrayList<>();
        for (StageChange change : view.history()) {
            BranchStageChangeResponse row = new BranchStageChangeResponse();
            row.setFromStage(change.getFromStage() == null ? null : change.getFromStage().name());
            row.setToStage(change.getToStage().name());
            row.setReason(change.getReason());
            row.setChangedAt(change.getChangedAt());
            history.add(row);
        }
        response.setHistory(history);
        return response;
    }

    public InFlightResponse toInFlight(InFlightSummary summary) {
        InFlightResponse response = new InFlightResponse();
        response.setAsAt(summary.asAt());
        response.setByStage(summary.byStage().stream().map(ApplicationMapper::line).toList());
        response.setByProduct(summary.byProduct().stream().map(ApplicationMapper::line).toList());
        response.setTotal(line(summary.total()));
        return response;
    }

    // ------------------------------------------------------------------ the customer and the public

    public MyApplicationSummaryResponse toMySummary(LoanApplication application) {
        CustomerStatusView status = CustomerStatusView.of(application.getStage());
        MyApplicationSummaryResponse response = new MyApplicationSummaryResponse();
        response.setApplicationRef(application.getApplicationRef());
        response.setProduct(application.getProduct().name());
        response.setRequestedAmount(application.getRequestedAmount());
        response.setAgreedAmount(agreedForCustomer(application));
        response.setTermMonths(application.getTermMonths());
        response.setStatus(status.name());
        response.setSubmittedAt(application.getSubmittedAt());
        response.setLastUpdated(application.getUpdatedAt());
        response.setDisbursedOn(application.getDisbursedOn());
        response.setCanWithdraw(StagePolicy.customerMayWithdraw(application.getStage()));
        return response;
    }

    public List<MyApplicationSummaryResponse> toMySummaries(List<LoanApplication> applications) {
        List<MyApplicationSummaryResponse> rows = new ArrayList<>(applications.size());
        for (LoanApplication application : applications) {
            rows.add(toMySummary(application));
        }
        return rows;
    }

    /**
     * The customer's journey: each customer-facing status in turn, with when it began. Staff stages that look the
     * same to a customer (screening, underwriting) are one step, and so is a step back inside them.
     */
    public MyApplicationDetailResponse toMyDetail(ApplicationService.ApplicationView view) {
        LoanApplication application = view.application();
        CustomerStatusView status = CustomerStatusView.of(application.getStage());
        MyApplicationDetailResponse response = new MyApplicationDetailResponse();
        response.setApplicationRef(application.getApplicationRef());
        response.setProduct(application.getProduct().name());
        response.setRequestedAmount(application.getRequestedAmount());
        response.setAgreedAmount(agreedForCustomer(application));
        response.setTermMonths(application.getTermMonths());
        response.setPurpose(application.getPurpose());
        response.setBranchName(application.getCustomer().getBranch().getName());
        response.setStatus(status.name());
        response.setMessage(status.message());
        response.setSubmittedAt(application.getSubmittedAt());
        response.setLastUpdated(application.getUpdatedAt());
        response.setDisbursedOn(application.getDisbursedOn());
        response.setCanWithdraw(StagePolicy.customerMayWithdraw(application.getStage()));

        List<JourneyStepResponse> journey = new ArrayList<>();
        CustomerStatusView previous = null;
        for (StageChange change : view.history()) {
            CustomerStatusView step = CustomerStatusView.of(change.getToStage());
            if (step == previous) {
                continue;
            }
            JourneyStepResponse row = new JourneyStepResponse();
            row.setStatus(step.name());
            row.setAt(change.getChangedAt());
            journey.add(row);
            previous = step;
        }
        response.setJourney(journey);
        return response;
    }

    public StatusLookupResponse toLookup(LoanApplication application) {
        StatusLookupResponse response = new StatusLookupResponse();
        response.setApplicationRef(application.getApplicationRef());
        response.setProduct(application.getProduct().name());
        response.setStatus(CustomerStatusView.of(application.getStage()).name());
        response.setLastUpdated(application.getUpdatedAt());
        return response;
    }

    // ------------------------------------------------------------------ helpers

    /** A customer is told the agreed amount once the loan is approved, not while underwriting is still working on it. */
    private static java.math.BigDecimal agreedForCustomer(LoanApplication application) {
        ApplicationStage stage = application.getStage();
        return stage == ApplicationStage.APPROVED || stage == ApplicationStage.DISBURSED
                ? application.getAgreedAmount() : null;
    }

    private static InFlightLineResponse line(InFlightSummary.Line line) {
        InFlightLineResponse response = new InFlightLineResponse();
        response.setStage(line.stage() == null ? null : line.stage().name());
        response.setProduct(line.product() == null ? null : line.product().name());
        response.setCount(line.count());
        response.setValue(line.value());
        response.setRequested(line.requested());
        return response;
    }

    private static String name(Customer customer) {
        return customer.getFirstName() + " " + customer.getLastName();
    }

    private static boolean hasNi(Customer customer) {
        return customer.getNationalInsuranceNumber() != null && !customer.getNationalInsuranceNumber().isBlank();
    }
}
