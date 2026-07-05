package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.domain.ConsultationNote;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.ConsultationNoteRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class ConsultationNoteService {

    private final ConsultationNoteRepository consultationNoteRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public ConsultationNoteService(ConsultationNoteRepository consultationNoteRepository,
                                    RlsSessionConfigurer rlsSessionConfigurer,
                                    AuditService auditService) {
        this.consultationNoteRepository = consultationNoteRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public ConsultationNote getForConsultation(UUID consultationId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return consultationNoteRepository.findByConsultationId(consultationId)
                .orElseThrow(() -> new NotFoundException("No consultation note for consultation: " + consultationId));
    }

    @Transactional
    public ConsultationNote updatePrescriberEdit(UUID consultationId, String editedText, UUID prescriberId) {
        rlsSessionConfigurer.applyForCurrentActor();
        ConsultationNote note = consultationNoteRepository.findByConsultationId(consultationId)
                .orElseThrow(() -> new NotFoundException("No consultation note for consultation: " + consultationId));

        String before = note.getPrescriberEditedText();
        note.setPrescriberEditedText(editedText);
        note.setEditedBy(prescriberId);
        note.setEditedAt(Instant.now());
        note = consultationNoteRepository.save(note);

        auditService.log("CONSULTATION_NOTE_EDITED", "consultation_note", note.getId().toString(),
                Map.of("prescriberEditedText", before == null ? "" : before),
                Map.of("prescriberEditedText", editedText));

        return note;
    }
}
