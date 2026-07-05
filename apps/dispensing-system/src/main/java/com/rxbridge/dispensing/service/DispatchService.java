package com.rxbridge.dispensing.service;

import com.rxbridge.dispensing.audit.AuditService;
import com.rxbridge.dispensing.courier.CourierProvider;
import com.rxbridge.dispensing.domain.DispensingOrder;
import com.rxbridge.dispensing.domain.DispensingOrderStatus;
import com.rxbridge.dispensing.domain.Dispatch;
import com.rxbridge.dispensing.repository.DispatchRepository;
import com.rxbridge.dispensing.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DispatchService {

    private final DispatchRepository dispatchRepository;
    private final DispensingOrderService dispensingOrderService;
    private final CourierProvider courierProvider;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public DispatchService(DispatchRepository dispatchRepository,
                            DispensingOrderService dispensingOrderService,
                            CourierProvider courierProvider,
                            RlsSessionConfigurer rlsSessionConfigurer,
                            AuditService auditService) {
        this.dispatchRepository = dispatchRepository;
        this.dispensingOrderService = dispensingOrderService;
        this.courierProvider = courierProvider;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public Dispatch dispatchOrder(UUID dispensingOrderId) {
        rlsSessionConfigurer.applyForCurrentActor();
        DispensingOrder order = dispensingOrderService.getOrder(dispensingOrderId);

        CourierProvider.DispatchResult result = courierProvider.dispatch(
                order.getId(), order.getShippingName(), order.getShippingAddress());

        Dispatch dispatch = new Dispatch();
        dispatch.setDispensingOrderId(order.getId());
        dispatch.setCourier(result.courier());
        dispatch.setTrackingNumber(result.trackingNumber());
        dispatch = dispatchRepository.save(dispatch);

        dispensingOrderService.updateStatus(order.getId(), DispensingOrderStatus.dispatched);

        auditService.log("ORDER_DISPATCHED", "dispatch", dispatch.getId().toString(),
                null, Map.of("courier", dispatch.getCourier(), "trackingNumber", dispatch.getTrackingNumber()));

        return dispatch;
    }

    @Transactional(readOnly = true)
    public List<Dispatch> listForOrder(UUID dispensingOrderId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return dispatchRepository.findByDispensingOrderId(dispensingOrderId);
    }
}
