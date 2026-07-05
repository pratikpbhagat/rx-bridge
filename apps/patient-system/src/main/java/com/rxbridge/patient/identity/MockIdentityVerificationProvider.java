package com.rxbridge.patient.identity;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MockIdentityVerificationProvider implements IdentityVerificationProvider {

    @Override
    public VerificationResult verify(UUID patientId, String verificationType) {
        String reference = "MOCK-ID-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        return new VerificationResult("MockIdentityProvider", reference, true);
    }
}
