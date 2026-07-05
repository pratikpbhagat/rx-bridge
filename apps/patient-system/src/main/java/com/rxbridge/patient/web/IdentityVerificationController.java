package com.rxbridge.patient.web;

import com.rxbridge.patient.domain.IdentityVerification;
import com.rxbridge.patient.service.IdentityVerificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/account/identity-verifications")
@PreAuthorize("hasRole('PATIENT')")
public class IdentityVerificationController {

    private final IdentityVerificationService identityVerificationService;

    public IdentityVerificationController(IdentityVerificationService identityVerificationService) {
        this.identityVerificationService = identityVerificationService;
    }

    @PostMapping("/{verificationType}")
    public IdentityVerificationResponse verify(@PathVariable String verificationType, Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        IdentityVerification result = identityVerificationService.verify(patientId, verificationType);
        return new IdentityVerificationResponse(result.getId(), result.getStatus().name(), result.getProvider());
    }

    public record IdentityVerificationResponse(UUID id, String status, String provider) {
    }
}
