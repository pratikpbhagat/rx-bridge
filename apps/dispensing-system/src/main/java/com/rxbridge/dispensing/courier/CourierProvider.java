package com.rxbridge.dispensing.courier;

import java.util.UUID;

/**
 * Adapter boundary for a real courier API (per the architecture doc: never
 * build this in-house). Swap {@link MockCourierProvider} for a real
 * implementation without touching callers.
 */
public interface CourierProvider {
    DispatchResult dispatch(UUID dispensingOrderId, String shippingName, String shippingAddress);

    record DispatchResult(String courier, String trackingNumber) {
    }
}
