package com.rxbridge.dispensing.repository;

import com.rxbridge.dispensing.domain.Dispatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DispatchRepository extends JpaRepository<Dispatch, UUID> {
    List<Dispatch> findByDispensingOrderId(UUID dispensingOrderId);
}
