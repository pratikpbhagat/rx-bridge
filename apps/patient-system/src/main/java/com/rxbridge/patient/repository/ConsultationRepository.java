package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConsultationRepository extends JpaRepository<Consultation, UUID> {
    List<Consultation> findByPatientIdAndTreatmentIdOrderBySubmittedAtDesc(UUID patientId, UUID treatmentId);

    Optional<Consultation> findFirstByPatientIdAndTreatmentIdAndOutcomeOrderBySubmittedAtDesc(
            UUID patientId, UUID treatmentId, Consultation.Outcome outcome);
}
