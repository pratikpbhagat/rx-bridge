package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.dispensing.DispensingClient;
import com.rxbridge.patient.dispensing.ReceiveOrderApiRequest;
import com.rxbridge.patient.domain.*;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.*;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final PatientRepository patientRepository;
    private final TreatmentRepository treatmentRepository;
    private final OrderRepository orderRepository;
    private final MessageRepository messageRepository;
    private final DispensingClient dispensingClient;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public PrescriptionService(PrescriptionRepository prescriptionRepository,
                                PatientRepository patientRepository,
                                TreatmentRepository treatmentRepository,
                                OrderRepository orderRepository,
                                MessageRepository messageRepository,
                                DispensingClient dispensingClient,
                                RlsSessionConfigurer rlsSessionConfigurer,
                                AuditService auditService) {
        this.prescriptionRepository = prescriptionRepository;
        this.patientRepository = patientRepository;
        this.treatmentRepository = treatmentRepository;
        this.orderRepository = orderRepository;
        this.messageRepository = messageRepository;
        this.dispensingClient = dispensingClient;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public Prescription create(UUID patientId, UUID consultationId, UUID treatmentId, String dosageInstructions,
                                Prescription.CreatedVia createdVia, UUID createdByStaffId, UUID subscriptionId) {
        rlsSessionConfigurer.applyForCurrentActor();
        Prescription prescription = new Prescription();
        prescription.setPatientId(patientId);
        prescription.setConsultationId(consultationId);
        prescription.setTreatmentId(treatmentId);
        prescription.setDosageInstructions(dosageInstructions);
        prescription.setCreatedVia(createdVia);
        prescription.setCreatedByStaffId(createdByStaffId);
        prescription.setSubscriptionId(subscriptionId);
        prescription = prescriptionRepository.save(prescription);

        auditService.log("PRESCRIPTION_CREATED", "prescription", prescription.getId().toString(), null,
                Map.of("status", prescription.getStatus().name(), "createdVia", createdVia.name()));

        return prescription;
    }

    @Transactional
    public Prescription attachSubscription(UUID prescriptionId, UUID subscriptionId) {
        rlsSessionConfigurer.applyForCurrentActor();
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new NotFoundException("Prescription not found: " + prescriptionId));
        prescription.setSubscriptionId(subscriptionId);
        return prescriptionRepository.save(prescription);
    }

    @Transactional(readOnly = true)
    public Prescription getById(UUID id) {
        rlsSessionConfigurer.applyForCurrentActor();
        return prescriptionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Prescription not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Prescription> reviewQueue() {
        rlsSessionConfigurer.applyForCurrentActor();
        return prescriptionRepository.findByStatusOrderByCreatedAtAsc(Prescription.Status.pending_review);
    }

    @Transactional(readOnly = true)
    public List<Prescription> forPatient(UUID patientId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return prescriptionRepository.findByPatientIdOrderByCreatedAtDesc(patientId);
    }

    @Transactional
    public Prescription approve(UUID prescriptionId, UUID prescriberId) {
        rlsSessionConfigurer.applyForCurrentActor();
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new NotFoundException("Prescription not found: " + prescriptionId));

        if (prescription.getStatus() != Prescription.Status.pending_review) {
            throw new IllegalStateException("Only pending_review prescriptions can be approved");
        }

        prescription.setStatus(Prescription.Status.approved);
        prescription.setPrescriberId(prescriberId);
        prescription.setApprovedAt(Instant.now());
        prescription = prescriptionRepository.save(prescription);

        auditService.log("PRESCRIPTION_APPROVED", "prescription", prescription.getId().toString(),
                Map.of("status", "pending_review"), Map.of("status", "approved", "prescriberId", String.valueOf(prescriberId)));

        notifyDispensingSystem(prescription);

        return prescription;
    }

    @Transactional
    public Prescription reject(UUID prescriptionId, UUID prescriberId, String reason) {
        rlsSessionConfigurer.applyForCurrentActor();
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new NotFoundException("Prescription not found: " + prescriptionId));

        if (prescription.getStatus() != Prescription.Status.pending_review) {
            throw new IllegalStateException("Only pending_review prescriptions can be rejected");
        }

        prescription.setStatus(Prescription.Status.rejected);
        prescription.setPrescriberId(prescriberId);
        prescription.setRejectedReason(reason);
        prescription = prescriptionRepository.save(prescription);

        auditService.log("PRESCRIPTION_REJECTED", "prescription", prescription.getId().toString(),
                Map.of("status", "pending_review"), Map.of("status", "rejected", "reason", reason));

        Message message = new Message();
        message.setPatientId(prescription.getPatientId());
        message.setStaffId(prescriberId);
        message.setPrescriptionId(prescription.getId());
        message.setSenderType(Message.SenderType.system);
        message.setBody("Your prescription request could not be approved. Reason: " + reason
                + ". Please contact your prescriber via messages if you have questions.");
        messageRepository.save(message);

        return prescription;
    }

    private void notifyDispensingSystem(Prescription prescription) {
        Patient patient = patientRepository.findById(prescription.getPatientId())
                .orElseThrow(() -> new NotFoundException("Patient not found: " + prescription.getPatientId()));
        Treatment treatment = treatmentRepository.findById(prescription.getTreatmentId())
                .orElseThrow(() -> new NotFoundException("Treatment not found: " + prescription.getTreatmentId()));
        Order order = orderRepository.findByPrescriptionId(prescription.getId())
                .orElseThrow(() -> new NotFoundException("Order not found for prescription: " + prescription.getId()));

        var response = dispensingClient.submitOrder(new ReceiveOrderApiRequest(
                order.getId().toString(),
                prescription.getId().toString(),
                treatment.getName(),
                prescription.getDosageInstructions(),
                patient.getName(),
                patient.getAddress() == null ? "" : patient.getAddress()
        ));

        auditService.log("DISPENSING_ORDER_SUBMITTED", "prescription", prescription.getId().toString(), null,
                Map.of("dispensingOrderId", response.id(), "dispensingStatus", response.status()));
    }
}
