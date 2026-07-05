package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.AccessLogEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AccessLogRepository extends JpaRepository<AccessLogEntry, UUID> {
}
