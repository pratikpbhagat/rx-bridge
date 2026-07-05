package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.IdentityVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface IdentityVerificationRepository extends JpaRepository<IdentityVerification, UUID> {
    List<IdentityVerification> findByPatientIdOrderByVerifiedAtDesc(UUID patientId);
}
