package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.Questionnaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface QuestionnaireRepository extends JpaRepository<Questionnaire, UUID> {
    Optional<Questionnaire> findByTreatmentIdAndActiveTrue(UUID treatmentId);
}
