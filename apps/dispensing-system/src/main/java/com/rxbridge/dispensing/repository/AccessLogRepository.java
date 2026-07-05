package com.rxbridge.dispensing.repository;

import com.rxbridge.dispensing.domain.AccessLogEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AccessLogRepository extends JpaRepository<AccessLogEntry, UUID> {
}
