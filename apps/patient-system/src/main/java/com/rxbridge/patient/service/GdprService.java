package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.domain.Patient;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.PatientRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Section 5's GDPR right-to-erasure vs. medical record retention conflict:
 * UK medical record retention requirements typically override an erasure
 * request for clinical records for a defined retention period. This is a
 * "soft anonymization" pathway — strip directly identifying fields, retain
 * the clinical record itself — never a hard delete, and never a blanket
 * refusal either. The retention-period policy decision belongs to the
 * client's compliance team, not a technical default; this endpoint just
 * implements the mechanism.
 */
@Service
public class GdprService {

    private final PatientRepository patientRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public GdprService(PatientRepository patientRepository, RlsSessionConfigurer rlsSessionConfigurer, AuditService auditService) {
        this.patientRepository = patientRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public Patient softAnonymize(UUID patientId) {
        rlsSessionConfigurer.applyForCurrentActor();
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("Patient not found: " + patientId));

        if (patient.getAnonymizedAt() != null) {
            throw new IllegalStateException("Patient record is already anonymized");
        }

        patient.setEmail("anonymized-" + patient.getId() + "@rxbridge.invalid");
        patient.setName("Anonymized Patient");
        patient.setAddress(null);
        patient.setPhone(null);
        patient.setPasswordHash(new BCryptPasswordEncoder().encode(UUID.randomUUID().toString()));
        patient.setAnonymizedAt(Instant.now());
        patient = patientRepository.save(patient);

        auditService.log("PATIENT_SOFT_ANONYMIZED", "patient", patient.getId().toString(), null,
                Map.of("anonymizedAt", patient.getAnonymizedAt().toString()));

        return patient;
    }
}
