package com.rxbridge.patient.web;

import com.rxbridge.patient.service.GdprService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/gdpr")
@PreAuthorize("hasAnyRole('MANAGER', 'DEVELOPER')")
public class GdprController {

    private final GdprService gdprService;

    public GdprController(GdprService gdprService) {
        this.gdprService = gdprService;
    }

    @PostMapping("/patients/{patientId}/anonymize")
    public void anonymize(@PathVariable UUID patientId) {
        gdprService.softAnonymize(patientId);
    }
}
