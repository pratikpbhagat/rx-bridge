package com.rxbridge.patient.identity;

import java.util.UUID;

/**
 * Adapter boundary for a real identity verification provider (Onfido, Yoti,
 * or similar — per the architecture doc, never build this in-house). We
 * store only the verification outcome and a provider reference ID; the
 * provider holds the actual document/biometric data under its own compliance
 * regime.
 */
public interface IdentityVerificationProvider {
    VerificationResult verify(UUID patientId, String verificationType);

    record VerificationResult(String providerName, String providerReferenceId, boolean passed) {
    }
}
