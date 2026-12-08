package com.calderbridge.banking.onboarding.repository;

import com.calderbridge.banking.onboarding.domain.Customer;
import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /**
     * The branch is fetched with the customer. {@code open-in-view} is off, so a lazy association would already be
     * closed by the time the web layer touched it.
     */
    @EntityGraph(attributePaths = "branch")
    Optional<Customer> findByCustomerRef(String customerRef);

    /** One page of customers. Every filter is optional (null means "any"). */
    @EntityGraph(attributePaths = "branch")
    @Query(value = """
            select c from Customer c
            where (:status is null or c.status = :status)
              and (:branchId is null or c.branch.id = :branchId)
              and (:q is null
                   or lower(c.customerRef) like lower(concat('%', :q, '%'))
                   or lower(c.firstName)   like lower(concat('%', :q, '%'))
                   or lower(c.lastName)    like lower(concat('%', :q, '%'))
                   or lower(c.email)       like lower(concat('%', :q, '%')))
            """,
            countQuery = """
            select count(c) from Customer c
            where (:status is null or c.status = :status)
              and (:branchId is null or c.branch.id = :branchId)
              and (:q is null
                   or lower(c.customerRef) like lower(concat('%', :q, '%'))
                   or lower(c.firstName)   like lower(concat('%', :q, '%'))
                   or lower(c.lastName)    like lower(concat('%', :q, '%'))
                   or lower(c.email)       like lower(concat('%', :q, '%')))
            """)
    Page<Customer> search(@Param("q") String q, @Param("status") CustomerStatus status,
                          @Param("branchId") Long branchId, Pageable pageable);

    /**
     * Every branch's customers and deposits, in one query: [branch id, customers, total on deposit]. Summed by the
     * database as DECIMAL, so not a penny is lost (ONB-309: the old code added the deposits up in a {@code float}).
     */
    @Query("""
            select c.branch.id, count(c), coalesce(sum(c.openingDeposit), 0)
            from Customer c group by c.branch.id
            """)
    List<Object[]> totalsByBranch();

    /** One branch's [customers, total on deposit]. */
    @Query("""
            select count(c), coalesce(sum(c.openingDeposit), 0)
            from Customer c where c.branch.id = :branchId
            """)
    List<Object[]> totalsForBranch(@Param("branchId") Long branchId);

    /** The customer records registered under an email address, oldest first. A customer logs in with this email. */
    @EntityGraph(attributePaths = "branch")
    List<Customer> findByEmailOrderByIdAsc(String email);
}
