package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.SubscriptionAdjustmentRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SubscriptionAdjustmentRequestRepository extends JpaRepository<SubscriptionAdjustmentRequest, UUID> {
    List<SubscriptionAdjustmentRequest> findByStatusOrderByCreatedAtAsc(SubscriptionAdjustmentRequest.Status status);
    List<SubscriptionAdjustmentRequest> findBySubscriptionIdOrderByCreatedAtDesc(UUID subscriptionId);
}
