package com.rxbridge.dispensing.courier;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MockCourierProvider implements CourierProvider {

    @Override
    public DispatchResult dispatch(UUID dispensingOrderId, String shippingName, String shippingAddress) {
        String trackingNumber = "MOCK-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        return new DispatchResult("MockCourier", trackingNumber);
    }
}
