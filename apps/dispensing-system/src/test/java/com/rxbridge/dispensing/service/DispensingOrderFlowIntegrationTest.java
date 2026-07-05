package com.rxbridge.dispensing.service;

import com.rxbridge.dispensing.AbstractIntegrationTest;
import com.rxbridge.dispensing.domain.DispensingOrder;
import com.rxbridge.dispensing.domain.DispensingOrderStatus;
import com.rxbridge.dispensing.dto.ReceiveOrderRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;

import static org.assertj.core.api.Assertions.assertThat;

class DispensingOrderFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private DispensingOrderService dispensingOrderService;
    @Autowired
    private LabelService labelService;
    @Autowired
    private DispatchService dispatchService;

    @Test
    @WithMockUser(roles = "MANAGER")
    void receiveLabelAndDispatchOrderTransitionsStatusCorrectly() {
        var request = new ReceiveOrderRequest(
                "ext-order-1", "ext-rx-1", "Sertraline 50mg",
                "Take one tablet daily", "Jamie Patient", "1 Test Street, London");

        DispensingOrder order = dispensingOrderService.receiveOrder(request);
        assertThat(order.getStatus()).isEqualTo(DispensingOrderStatus.received);

        // Idempotent retry of the same external reference should not create a duplicate.
        DispensingOrder retried = dispensingOrderService.receiveOrder(request);
        assertThat(retried.getId()).isEqualTo(order.getId());

        var label = labelService.generateLabel(order.getId());
        assertThat(label.getDispensingOrderId()).isEqualTo(order.getId());
        assertThat(dispensingOrderService.getOrder(order.getId()).getStatus()).isEqualTo(DispensingOrderStatus.labeled);

        var dispatch = dispatchService.dispatchOrder(order.getId());
        assertThat(dispatch.getTrackingNumber()).startsWith("MOCK-");
        assertThat(dispensingOrderService.getOrder(order.getId()).getStatus()).isEqualTo(DispensingOrderStatus.dispatched);
    }
}
