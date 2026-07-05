package com.rxbridge.dispensing.service;

import com.rxbridge.dispensing.audit.AuditService;
import com.rxbridge.dispensing.domain.DispensingOrder;
import com.rxbridge.dispensing.domain.DispensingOrderStatus;
import com.rxbridge.dispensing.domain.Label;
import com.rxbridge.dispensing.repository.LabelRepository;
import com.rxbridge.dispensing.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LabelService {

    private final LabelRepository labelRepository;
    private final DispensingOrderService dispensingOrderService;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public LabelService(LabelRepository labelRepository,
                         DispensingOrderService dispensingOrderService,
                         RlsSessionConfigurer rlsSessionConfigurer,
                         AuditService auditService) {
        this.labelRepository = labelRepository;
        this.dispensingOrderService = dispensingOrderService;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public Label generateLabel(UUID dispensingOrderId) {
        rlsSessionConfigurer.applyForCurrentActor();
        DispensingOrder order = dispensingOrderService.getOrder(dispensingOrderId);

        Label label = new Label();
        label.setDispensingOrderId(order.getId());
        label.setLabelData(Map.of(
                "treatmentName", order.getTreatmentName(),
                "dosageInstructions", order.getDosageInstructions(),
                "shippingName", order.getShippingName(),
                "shippingAddress", order.getShippingAddress(),
                "generatedAt", Instant.now().toString()
        ));
        label = labelRepository.save(label);

        dispensingOrderService.updateStatus(order.getId(), DispensingOrderStatus.labeled);

        auditService.log("LABEL_GENERATED", "label", label.getId().toString(),
                null, Map.of("dispensingOrderId", order.getId().toString()));

        return label;
    }

    @Transactional(readOnly = true)
    public List<Label> listForOrder(UUID dispensingOrderId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return labelRepository.findByDispensingOrderId(dispensingOrderId);
    }
}
