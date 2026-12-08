package com.calderbridge.banking.onboarding.repository;

import com.calderbridge.banking.onboarding.domain.CustomerNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Notes are only ever added: nothing here updates or deletes one. */
public interface CustomerNoteRepository extends JpaRepository<CustomerNote, Long> {

    /** Newest first. The id breaks ties between two notes for the same instant. */
    List<CustomerNote> findByCustomerIdOrderByOccurredAtDescIdDesc(Long customerId);
}
