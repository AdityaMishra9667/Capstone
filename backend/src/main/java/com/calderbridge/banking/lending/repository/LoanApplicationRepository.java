package com.calderbridge.banking.lending.repository;

import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.LoanApplication;
import com.calderbridge.banking.lending.domain.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    /** The customer and their branch come with the application: {@code open-in-view} is off. */
    @EntityGraph(attributePaths = {"customer", "customer.branch"})
    Optional<LoanApplication> findByApplicationRef(String applicationRef);

    /**
     * The same, holding a row lock until the transaction ends. Everything that changes an application's stage reads
     * it this way, so two people moving one application at once are taken one after the other, and the second sees
     * the first one's stage (and is refused with STALE_STAGE).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from LoanApplication a join fetch a.customer c join fetch c.branch where a.applicationRef = :ref")
    Optional<LoanApplication> lockByApplicationRef(@Param("ref") String applicationRef);

    /** One page of applications. Every filter is optional (null means "any"). */
    @EntityGraph(attributePaths = {"customer", "customer.branch"})
    @Query(value = """
            select a from LoanApplication a join a.customer c
            where (:stage is null or a.stage = :stage)
              and (:product is null or a.product = :product)
              and (:branchId is null or c.branch.id = :branchId)
              and (:q is null
                   or lower(a.applicationRef) like lower(concat('%', :q, '%'))
                   or lower(c.customerRef)    like lower(concat('%', :q, '%'))
                   or lower(c.lastName)       like lower(concat('%', :q, '%'))
                   or lower(c.firstName)      like lower(concat('%', :q, '%')))
            """,
            countQuery = """
            select count(a) from LoanApplication a join a.customer c
            where (:stage is null or a.stage = :stage)
              and (:product is null or a.product = :product)
              and (:branchId is null or c.branch.id = :branchId)
              and (:q is null
                   or lower(a.applicationRef) like lower(concat('%', :q, '%'))
                   or lower(c.customerRef)    like lower(concat('%', :q, '%'))
                   or lower(c.lastName)       like lower(concat('%', :q, '%'))
                   or lower(c.firstName)      like lower(concat('%', :q, '%')))
            """)
    Page<LoanApplication> search(@Param("q") String q, @Param("stage") ApplicationStage stage,
                                 @Param("product") Product product, @Param("branchId") Long branchId,
                                 Pageable pageable);

    /** Every application one customer has made, newest first. */
    @EntityGraph(attributePaths = {"customer", "customer.branch"})
    List<LoanApplication> findByCustomerIdOrderBySubmittedAtDescIdDesc(Long customerId);

    /** An open application this customer already has for this product, if there is one. */
    Optional<LoanApplication> findFirstByCustomerIdAndProductAndStageIn(Long customerId, Product product,
                                                                       Collection<ApplicationStage> stages);

    /**
     * In flight, per stage: [stage, applications, value, requested]. The value takes the agreed amount where there is
     * one and the requested amount otherwise, application by application, in the database.
     */
    @Query("""
            select a.stage, count(a), coalesce(sum(coalesce(a.agreedAmount, a.requestedAmount)), 0),
                   coalesce(sum(a.requestedAmount), 0)
            from LoanApplication a
            where a.stage in :open
            group by a.stage
            """)
    List<Object[]> inFlightByStage(@Param("open") Collection<ApplicationStage> open);

    /** The same, per product: [product, applications, value, requested]. */
    @Query("""
            select a.product, count(a), coalesce(sum(coalesce(a.agreedAmount, a.requestedAmount)), 0),
                   coalesce(sum(a.requestedAmount), 0)
            from LoanApplication a
            where a.stage in :open
            group by a.product
            """)
    List<Object[]> inFlightByProduct(@Param("open") Collection<ApplicationStage> open);
}
