package com.rxbridge.dispensing.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "dispatches")
@Getter
@Setter
@NoArgsConstructor
public class Dispatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "dispensing_order_id", nullable = false)
    private UUID dispensingOrderId;

    @Column(name = "courier", nullable = false)
    private String courier;

    @Column(name = "tracking_number", nullable = false)
    private String trackingNumber;

    @Column(name = "dispatched_at", nullable = false)
    private Instant dispatchedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false)
    private DeliveryStatus deliveryStatus = DeliveryStatus.in_transit;

    public enum DeliveryStatus {
        in_transit, delivered, failed, returned
    }
}
