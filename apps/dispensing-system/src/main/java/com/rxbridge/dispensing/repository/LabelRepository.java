package com.rxbridge.dispensing.repository;

import com.rxbridge.dispensing.domain.Label;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LabelRepository extends JpaRepository<Label, UUID> {
    List<Label> findByDispensingOrderId(UUID dispensingOrderId);
}
