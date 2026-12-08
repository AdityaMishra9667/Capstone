package com.calderbridge.banking.onboarding.web.mapper;

import com.calderbridge.banking.onboarding.domain.Branch;
import com.calderbridge.banking.onboarding.service.BranchService;
import com.calderbridge.banking.onboarding.web.dto.BranchResponse;
import org.springframework.stereotype.Component;

@Component
public class BranchMapper {

    public BranchResponse toResponse(BranchService.BranchTotals totals) {
        Branch branch = totals.branch();
        BranchResponse response = new BranchResponse();
        response.setBranchRef(branch.getBranchRef());
        response.setName(branch.getName());
        response.setTown(branch.getTown());
        response.setRegion(branch.getRegion() == null ? null : branch.getRegion().name());
        response.setSortCode(branch.getSortCode());
        response.setOpenedOn(branch.getOpenedOn());
        response.setCustomerCount(totals.customerCount());
        response.setTotalOnDeposit(totals.totalOnDeposit());
        return response;
    }
}
