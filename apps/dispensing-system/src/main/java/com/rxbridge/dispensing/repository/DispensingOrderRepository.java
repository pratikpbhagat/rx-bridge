package com.rxbridge.dispensing.repository;

import com.rxbridge.dispensing.domain.DispensingOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DispensingOrderRepository extends JpaRepository<DispensingOrder, UUID> {
    Optional<DispensingOrder> findByExternalOrderReference(String externalOrderReference);
}
