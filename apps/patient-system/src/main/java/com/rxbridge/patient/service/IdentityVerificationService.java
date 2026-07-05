package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.domain.IdentityVerification;
import com.rxbridge.patient.domain.Patient;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.identity.IdentityVerificationProvider;
import com.rxbridge.patient.repository.IdentityVerificationRepository;
import com.rxbridge.patient.repository.PatientRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Per Section 4: only the verification result and a provider reference ID
 * are stored here — never raw documents/biometrics, which stay with the
 * (mocked) third-party provider under its own compliance regime.
 */
@Service
public class IdentityVerificationService {

    private final IdentityVerificationRepository identityVerificationRepository;
    private final PatientRepository patientRepository;
    private final IdentityVerificationProvider provider;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public IdentityVerificationService(IdentityVerificationRepository identityVerificationRepository,
                                        PatientRepository patientRepository,
                                        IdentityVerificationProvider provider,
                                        RlsSessionConfigurer rlsSessionConfigurer,
                                        AuditService auditService) {
        this.identityVerificationRepository = identityVerificationRepository;
        this.patientRepository = patientRepository;
        this.provider = provider;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public IdentityVerification verify(UUID patientId, String verificationType) {
        rlsSessionConfigurer.applyForCurrentActor();
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("Patient not found: " + patientId));

        var result = provider.verify(patientId, verificationType);

        IdentityVerification verification = new IdentityVerification();
        verification.setPatientId(patientId);
        verification.setVerificationType(IdentityVerification.VerificationType.valueOf(verificationType));
        verification.setProviderReferenceId(result.providerReferenceId());
        verification.setProvider(result.providerName());
        verification.setStatus(result.passed() ? IdentityVerification.Status.passed : IdentityVerification.Status.failed);
        verification.setVerifiedAt(Instant.now());
        verification = identityVerificationRepository.save(verification);

        patient.setIdentityVerificationStatus(result.passed()
                ? Patient.IdentityVerificationStatus.passed
                : Patient.IdentityVerificationStatus.failed);
        patientRepository.save(patient);

        auditService.log("IDENTITY_VERIFICATION_COMPLETED", "identity_verification", verification.getId().toString(),
                null, Map.of("status", verification.getStatus().name(), "provider", result.providerName()));

        return verification;
    }
}
