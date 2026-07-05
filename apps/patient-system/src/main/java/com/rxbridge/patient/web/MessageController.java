package com.rxbridge.patient.web;

import com.rxbridge.patient.dto.MessageResponse;
import com.rxbridge.patient.dto.SendMessageRequest;
import com.rxbridge.patient.service.MessagingService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class MessageController {

    private final MessagingService messagingService;

    public MessageController(MessagingService messagingService) {
        this.messagingService = messagingService;
    }

    @GetMapping("/account/messages")
    @PreAuthorize("hasRole('PATIENT')")
    public List<MessageResponse> myMessages(Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        return messagingService.forPatient(patientId).stream().map(MessageResponse::from).toList();
    }

    @PostMapping("/account/messages")
    @PreAuthorize("hasRole('PATIENT')")
    public MessageResponse sendAsPatient(@Valid @RequestBody SendMessageRequest request, Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        return MessageResponse.from(messagingService.sendFromPatient(patientId, request.body()));
    }

    @GetMapping("/prescriber/patients/{patientId}/messages")
    @PreAuthorize("hasAnyRole('PRESCRIBER', 'MANAGER', 'DEVELOPER')")
    public List<MessageResponse> patientMessages(@PathVariable UUID patientId) {
        return messagingService.forPatient(patientId).stream().map(MessageResponse::from).toList();
    }

    @PostMapping("/prescriber/patients/{patientId}/messages")
    @PreAuthorize("hasAnyRole('PRESCRIBER', 'MANAGER', 'DEVELOPER')")
    public MessageResponse sendAsStaff(@PathVariable UUID patientId, @Valid @RequestBody SendMessageRequest request,
                                        Authentication authentication) {
        UUID staffId = UUID.fromString(authentication.getName());
        return MessageResponse.from(messagingService.sendFromStaff(patientId, staffId, request.body()));
    }
}
