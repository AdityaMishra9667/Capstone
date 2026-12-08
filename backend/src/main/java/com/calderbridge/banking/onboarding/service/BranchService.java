package com.calderbridge.banking.onboarding.service;

import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.domain.Branch;
import com.calderbridge.banking.onboarding.repository.BranchRepository;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The branch network and what each branch holds. Head Office reconcile the totals against the ledger at the end of
 * every month, so they are summed by the database in DECIMAL and never in floating point (ONB-309).
 */
@Service
public class BranchService {

    private final BranchRepository branchRepository;
    private final CustomerRepository customerRepository;
    private final BankAuditLogger auditLogger;

    public BranchService(BranchRepository branchRepository,
                         CustomerRepository customerRepository,
                         BankAuditLogger auditLogger) {
        this.branchRepository = branchRepository;
        this.customerRepository = customerRepository;
        this.auditLogger = auditLogger;
    }

    /** Every branch, by name, with its customers and deposits. Two queries, however many branches there are. */
    @Transactional(readOnly = true)
    public List<BranchTotals> list() {
        Map<Long, Object[]> totals = new HashMap<>();
        for (Object[] row : customerRepository.totalsByBranch()) {
            totals.put(((Number) row[0]).longValue(), row);
        }
        List<BranchTotals> result = new ArrayList<>();
        for (Branch branch : branchRepository.findAllByOrderByNameAsc()) {
            Object[] row = totals.get(branch.getId());
            result.add(row == null
                    ? new BranchTotals(branch, 0, BigDecimal.ZERO.setScale(2))
                    : new BranchTotals(branch, ((Number) row[1]).longValue(), money(row[2])));
        }
        auditLogger.listed("branch", result.size());
        return result;
    }

    @Transactional(readOnly = true)
    public BranchTotals get(String branchRef) {
        Branch branch = branchRepository.findByBranchRef(branchRef.toUpperCase())
                .orElseThrow(() -> new BranchNotFoundException(branchRef));
        Object[] row = customerRepository.totalsForBranch(branch.getId()).get(0);
        auditLogger.viewed("branch", branch.getBranchRef());
        return new BranchTotals(branch, ((Number) row[0]).longValue(), money(row[1]));
    }

    static BigDecimal money(Object value) {
        BigDecimal amount = value instanceof BigDecimal decimal ? decimal : new BigDecimal(String.valueOf(value));
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** A branch with how many customers are registered there and what they hold on deposit. */
    public record BranchTotals(Branch branch, long customerCount, BigDecimal totalOnDeposit) {
    }
}
