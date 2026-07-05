package com.rxbridge.dispensing.repository;

import com.rxbridge.dispensing.domain.DispensingStaffUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DispensingStaffUserRepository extends JpaRepository<DispensingStaffUser, UUID> {
    Optional<DispensingStaffUser> findByEmail(String email);
}
