package com.calderbridge.banking.lending.repository;

import com.calderbridge.banking.lending.domain.ApplicationStage;
import com.calderbridge.banking.lending.domain.StageChange;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** The stage history. Only ever added to: nothing here updates or deletes, and the table refuses it anyway. */
public interface StageChangeRepository extends JpaRepository<StageChange, Long> {

    /** Oldest first. The id breaks ties between two changes recorded in the same instant. */
    List<StageChange> findByApplicationIdOrderByChangedAtAscIdAsc(Long applicationId);

    /** The latest move into a stage: who last put the application into underwriting, for the four-eyes rule. */
    Optional<StageChange> findFirstByApplicationIdAndToStageOrderByChangedAtDescIdDesc(Long applicationId,
                                                                                    ApplicationStage toStage);
}
