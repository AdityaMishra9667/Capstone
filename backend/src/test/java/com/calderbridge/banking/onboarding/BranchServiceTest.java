package com.calderbridge.banking.onboarding;

import com.calderbridge.banking.Fixtures;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import com.calderbridge.banking.onboarding.repository.BranchRepository;
import com.calderbridge.banking.onboarding.repository.CustomerRepository;
import com.calderbridge.banking.onboarding.service.BranchService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * ONB-309. The branch totals used to be added up in a {@code float}, which loses whole pence on a large book. They
 * are now one grouped SUM in the database; the real figures are pinned against the seed in {@code SeedDataIT}.
 */
class BranchServiceTest {

    private final BranchRepository branches = mock(BranchRepository.class);
    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final BranchService service = new BranchService(branches, customers, mock(BankAuditLogger.class));

    @Test
    void theTotalIsTheDatabasesDecimalSum_toThePenny() {
        given(branches.findByBranchRef("BR-0001")).willReturn(Optional.of(Fixtures.kingsbridge()));
        given(customers.totalsForBranch(1L)).willReturn(List.<Object[]>of(new Object[] {15L, new BigDecimal("1284350.09")}));

        BranchService.BranchTotals totals = service.get("br-0001");

        assertThat(totals.totalOnDeposit()).isEqualTo(new BigDecimal("1284350.09"));
        assertThat(totals.customerCount()).isEqualTo(15);
    }

    @Test
    void theList_isTwoQueries_andABranchWithNoCustomersHoldsNothing() {
        given(branches.findAllByOrderByNameAsc()).willReturn(List.of(Fixtures.kingsbridge(), Fixtures.marsdenGate()));
        given(customers.totalsByBranch()).willReturn(List.<Object[]>of(new Object[] {1L, 15L, new BigDecimal("1023839.27")}));

        List<BranchService.BranchTotals> list = service.list();

        assertThat(list).hasSize(2);
        assertThat(list.get(0).totalOnDeposit()).isEqualTo(new BigDecimal("1023839.27"));
        assertThat(list.get(1).customerCount()).isZero();
        assertThat(list.get(1).totalOnDeposit()).isEqualTo(new BigDecimal("0.00"));
        verify(customers, never()).totalsForBranch(org.mockito.ArgumentMatchers.anyLong());
    }
}
