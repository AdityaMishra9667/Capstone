package com.calderbridge.banking.onboarding.web.mapper;

import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.web.dto.CustomerDetailResponse;
import com.calderbridge.banking.onboarding.web.dto.CustomerSummaryResponse;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Hand-written on purpose. The team looked at MapStruct and decided that being able to read exactly which fields
 * cross the boundary was worth more than the generated code. The sanctions screening note never does.
 */
@Component
public class CustomerMapper {

    public CustomerSummaryResponse toSummary(Customer customer) {
        CustomerSummaryResponse response = new CustomerSummaryResponse();
        response.setCustomerRef(customer.getCustomerRef());
        response.setFirstName(customer.getFirstName());
        response.setLastName(customer.getLastName());
        response.setEmail(customer.getEmail());
        response.setPhone(customer.getPhone());
        response.setOpeningDeposit(customer.getOpeningDeposit());
        response.setStatus(customer.getStatus() == null ? null : customer.getStatus().name());
        response.setBranchRef(customer.getBranch() == null ? null : customer.getBranch().getBranchRef());
        response.setBranchName(customer.getBranch() == null ? null : customer.getBranch().getName());
        return response;
    }

    public List<CustomerSummaryResponse> toSummaries(List<Customer> customers) {
        List<CustomerSummaryResponse> responses = new ArrayList<>(customers.size());
        for (Customer customer : customers) {
            responses.add(toSummary(customer));
        }
        return responses;
    }

    public CustomerDetailResponse toDetail(Customer customer) {
        CustomerDetailResponse response = new CustomerDetailResponse();
        response.setCustomerRef(customer.getCustomerRef());
        response.setFirstName(customer.getFirstName());
        response.setLastName(customer.getLastName());
        response.setDateOfBirth(customer.getDateOfBirth());
        response.setEmail(customer.getEmail());
        response.setPhone(customer.getPhone());
        response.setOpeningDeposit(customer.getOpeningDeposit());
        response.setStatus(customer.getStatus().name());
        response.setBranchRef(customer.getBranch().getBranchRef());
        response.setBranchName(customer.getBranch().getName());
        response.setHasNationalInsuranceNumber(customer.getNationalInsuranceNumber() != null
                && !customer.getNationalInsuranceNumber().isBlank());
        response.setOnboardedAt(customer.getOnboardedAt());
        response.setLastContactedAt(customer.getLastContactedAt());
        response.setVersion(customer.getVersion());
        return response;
    }
}
