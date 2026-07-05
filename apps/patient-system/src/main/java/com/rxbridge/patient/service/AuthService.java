package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.domain.Patient;
import com.rxbridge.patient.domain.StaffUser;
import com.rxbridge.patient.dto.*;
import com.rxbridge.patient.repository.PatientRepository;
import com.rxbridge.patient.repository.StaffUserRepository;
import com.rxbridge.patient.security.JwtService;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final PatientRepository patientRepository;
    private final StaffUserRepository staffUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final RlsSessionConfigurer rlsSessionConfigurer;

    public AuthService(PatientRepository patientRepository, StaffUserRepository staffUserRepository,
                        PasswordEncoder passwordEncoder, JwtService jwtService, AuditService auditService,
                        RlsSessionConfigurer rlsSessionConfigurer) {
        this.patientRepository = patientRepository;
        this.staffUserRepository = staffUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
    }

    @Transactional
    public LoginResponse registerPatient(PatientRegisterRequest request) {
        rlsSessionConfigurer.applyForCurrentActor();
        patientRepository.findByEmail(request.email()).ifPresent(p -> {
            throw new IllegalStateException("An account with this email already exists");
        });

        Patient patient = new Patient();
        patient.setEmail(request.email());
        patient.setPasswordHash(passwordEncoder.encode(request.password()));
        patient.setName(request.name());
        patient.setDob(request.dob());
        patient.setAddress(request.address());
        patient.setPhone(request.phone());
        patient = patientRepository.save(patient);

        auditService.log("PATIENT_REGISTERED", "patient", patient.getId().toString(), null,
                java.util.Map.of("email", patient.getEmail()));

        String token = jwtService.generateToken(patient.getId().toString(), "PATIENT");
        return new LoginResponse(token, "PATIENT", patient.getName());
    }

    @Transactional(readOnly = true)
    public LoginResponse loginPatient(PatientLoginRequest request) {
        rlsSessionConfigurer.applyForCurrentActor();
        Patient patient = patientRepository.findByEmail(request.email())
                .filter(p -> p.getAnonymizedAt() == null)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), patient.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        String token = jwtService.generateToken(patient.getId().toString(), "PATIENT");
        return new LoginResponse(token, "PATIENT", patient.getName());
    }

    @Transactional(readOnly = true)
    public LoginResponse loginStaff(StaffLoginRequest request) {
        rlsSessionConfigurer.applyForCurrentActor();
        StaffUser staff = staffUserRepository.findByEmail(request.email())
                .filter(StaffUser::isActive)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), staff.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        String token = jwtService.generateToken(staff.getId().toString(), staff.getRole().name());
        return new LoginResponse(token, staff.getRole().name(), staff.getFullName());
    }
}
