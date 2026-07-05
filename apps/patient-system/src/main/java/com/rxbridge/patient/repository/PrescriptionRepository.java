package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {
    List<Prescription> findByStatusOrderByCreatedAtAsc(Prescription.Status status);
    List<Prescription> findByPatientIdOrderByCreatedAtDesc(UUID patientId);
}
