package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {
    List<Subscription> findByPatientIdOrderByCreatedAtDesc(UUID patientId);
    List<Subscription> findByStatusAndNextIssueDateLessThanEqual(Subscription.Status status, LocalDate date);
}
