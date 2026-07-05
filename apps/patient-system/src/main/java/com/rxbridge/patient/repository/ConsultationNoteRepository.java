package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.ConsultationNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConsultationNoteRepository extends JpaRepository<ConsultationNote, UUID> {
    Optional<ConsultationNote> findByConsultationId(UUID consultationId);
}
