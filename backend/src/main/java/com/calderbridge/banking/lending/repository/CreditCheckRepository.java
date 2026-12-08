package com.calderbridge.banking.lending.repository;

import com.calderbridge.banking.lending.domain.CreditCheck;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditCheckRepository extends JpaRepository<CreditCheck, Long> {

    /** Newest first. */
    List<CreditCheck> findByApplicationIdOrderByCheckedAtDescIdDesc(Long applicationId);

    boolean existsByApplicationId(Long applicationId);
}
