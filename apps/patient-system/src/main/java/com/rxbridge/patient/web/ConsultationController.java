package com.rxbridge.patient.web;

import com.rxbridge.patient.domain.Consultation;
import com.rxbridge.patient.dto.ConsultationResponse;
import com.rxbridge.patient.dto.SubmitConsultationRequest;
import com.rxbridge.patient.service.ConsultationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/consultations")
public class ConsultationController {

    private final ConsultationService consultationService;

    public ConsultationController(ConsultationService consultationService) {
        this.consultationService = consultationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public ConsultationResponse submit(@Valid @RequestBody SubmitConsultationRequest request, Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        var result = consultationService.submit(patientId, request.treatmentId(), request.answers(),
                Consultation.CreatedVia.patient_web, null);
        return ConsultationResponse.from(result.consultation(), result.additionalVisibleQuestionIds());
    }
}
