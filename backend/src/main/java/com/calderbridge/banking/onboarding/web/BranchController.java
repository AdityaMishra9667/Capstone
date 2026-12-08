package com.calderbridge.banking.onboarding.web;

import com.calderbridge.banking.onboarding.service.BranchService;
import com.calderbridge.banking.onboarding.web.dto.BranchResponse;
import com.calderbridge.banking.onboarding.web.mapper.BranchMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/branches")
@Tag(name = "Branches", description = "The branch network, and what each branch holds (Lending only)")
public class BranchController {

    private final BranchService branchService;
    private final BranchMapper branchMapper;

    public BranchController(BranchService branchService, BranchMapper branchMapper) {
        this.branchService = branchService;
        this.branchMapper = branchMapper;
    }

    @GetMapping
    @Operation(summary = "Every branch, by name, with its customers and what they hold on deposit")
    public List<BranchResponse> list() {
        List<BranchResponse> responses = new ArrayList<>();
        for (BranchService.BranchTotals totals : branchService.list()) {
            responses.add(branchMapper.toResponse(totals));
        }
        return responses;
    }

    @GetMapping("/{branchRef}")
    @Operation(summary = "One branch")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The branch"),
            @ApiResponse(responseCode = "404", description = "BRANCH_NOT_FOUND")
    })
    public BranchResponse get(@PathVariable String branchRef) {
        return branchMapper.toResponse(branchService.get(branchRef));
    }
}
