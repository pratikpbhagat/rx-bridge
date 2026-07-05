package com.rxbridge.patient.web;

import com.rxbridge.patient.dto.*;
import com.rxbridge.patient.service.ConsultationNoteService;
import com.rxbridge.patient.service.PrescriptionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/prescriber")
@PreAuthorize("hasAnyRole('PRESCRIBER', 'MANAGER', 'DEVELOPER')")
public class PrescriberController {

    private final PrescriptionService prescriptionService;
    private final ConsultationNoteService consultationNoteService;

    public PrescriberController(PrescriptionService prescriptionService, ConsultationNoteService consultationNoteService) {
        this.prescriptionService = prescriptionService;
        this.consultationNoteService = consultationNoteService;
    }

    @GetMapping("/queue")
    public List<PrescriptionResponse> queue() {
        return prescriptionService.reviewQueue().stream().map(PrescriptionResponse::from).toList();
    }

    @GetMapping("/prescriptions/{id}")
    public PrescriptionResponse getPrescription(@PathVariable UUID id) {
        return PrescriptionResponse.from(prescriptionService.getById(id));
    }

    @PostMapping("/prescriptions/{id}/approve")
    public PrescriptionResponse approve(@PathVariable UUID id, Authentication authentication) {
        UUID prescriberId = UUID.fromString(authentication.getName());
        return PrescriptionResponse.from(prescriptionService.approve(id, prescriberId));
    }

    @PostMapping("/prescriptions/{id}/reject")
    public PrescriptionResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectPrescriptionRequest request,
                                        Authentication authentication) {
        UUID prescriberId = UUID.fromString(authentication.getName());
        return PrescriptionResponse.from(prescriptionService.reject(id, prescriberId, request.reason()));
    }

    @GetMapping("/consultations/{consultationId}/note")
    public ConsultationNoteResponse getNote(@PathVariable UUID consultationId) {
        return ConsultationNoteResponse.from(consultationNoteService.getForConsultation(consultationId));
    }

    @PutMapping("/consultations/{consultationId}/note")
    public ConsultationNoteResponse updateNote(@PathVariable UUID consultationId,
                                                @Valid @RequestBody UpdateConsultationNoteRequest request,
                                                Authentication authentication) {
        UUID prescriberId = UUID.fromString(authentication.getName());
        return ConsultationNoteResponse.from(
                consultationNoteService.updatePrescriberEdit(consultationId, request.editedText(), prescriberId));
    }

}
