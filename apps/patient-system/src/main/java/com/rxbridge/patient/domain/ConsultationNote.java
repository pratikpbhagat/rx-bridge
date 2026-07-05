package com.rxbridge.patient.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consultation_notes")
@Getter
@Setter
@NoArgsConstructor
public class ConsultationNote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "consultation_id", nullable = false)
    private UUID consultationId;

    @Column(name = "auto_drafted_text", nullable = false, columnDefinition = "TEXT")
    private String autoDraftedText;

    @Column(name = "prescriber_edited_text", columnDefinition = "TEXT")
    private String prescriberEditedText;

    @Column(name = "edited_by")
    private UUID editedBy;

    @Column(name = "edited_at")
    private Instant editedAt;
}
