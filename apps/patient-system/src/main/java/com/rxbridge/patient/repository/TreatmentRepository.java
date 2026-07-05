package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.Treatment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TreatmentRepository extends JpaRepository<Treatment, UUID> {
    Optional<Treatment> findBySlug(String slug);
}
