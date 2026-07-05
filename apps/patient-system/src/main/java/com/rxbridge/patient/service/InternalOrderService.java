package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.domain.Consultation;
import com.rxbridge.patient.domain.Order;
import com.rxbridge.patient.domain.Prescription;
import com.rxbridge.patient.domain.Treatment;
import com.rxbridge.patient.dto.InternalOrderCreateRequest;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.OrderRepository;
import com.rxbridge.patient.repository.TreatmentRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Section 3.4: a staff-restricted tool for patients handled outside the
 * normal website flow (phone consultations, exceptional cases). Deliberately
 * writes through the exact same tables and audit log as the patient-web
 * flow — created_via='internal_tool' / created_by=staff_id flag it, rather
 * than a parallel, unaudited path.
 */
@Service
public class InternalOrderService {

    private final ConsultationService consultationService;
    private final PrescriptionService prescriptionService;
    private final OrderRepository orderRepository;
    private final TreatmentRepository treatmentRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public InternalOrderService(ConsultationService consultationService,
                                 PrescriptionService prescriptionService,
                                 OrderRepository orderRepository,
                                 TreatmentRepository treatmentRepository,
                                 RlsSessionConfigurer rlsSessionConfigurer,
                                 AuditService auditService) {
        this.consultationService = consultationService;
        this.prescriptionService = prescriptionService;
        this.orderRepository = orderRepository;
        this.treatmentRepository = treatmentRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public Order createOrderChain(InternalOrderCreateRequest request, UUID staffId) {
        rlsSessionConfigurer.applyForCurrentActor();

        ConsultationService.ConsultationResult result = consultationService.submit(
                request.patientId(), request.treatmentId(), request.answers(),
                Consultation.CreatedVia.internal_tool, staffId);

        if (result.consultation().getOutcome() != Consultation.Outcome.proceed) {
            throw new IllegalStateException(
                    "Consultation outcome was " + result.consultation().getOutcome() + " — cannot create an order chain");
        }

        Treatment treatment = treatmentRepository.findById(request.treatmentId())
                .orElseThrow(() -> new NotFoundException("Treatment not found: " + request.treatmentId()));

        Prescription prescription = prescriptionService.create(
                request.patientId(), result.consultation().getId(), request.treatmentId(),
                request.dosageInstructions(), Prescription.CreatedVia.internal_tool, staffId, null);

        Order order = new Order();
        order.setPrescriptionId(prescription.getId());
        order.setPatientId(request.patientId());
        order.setTotalAmount(treatment.getBasePrice());
        order = orderRepository.save(order);

        auditService.log("INTERNAL_ORDER_CHAIN_CREATED", "order", order.getId().toString(), null,
                Map.of("prescriptionId", prescription.getId().toString(), "createdBy", staffId.toString()));

        return order;
    }
}
