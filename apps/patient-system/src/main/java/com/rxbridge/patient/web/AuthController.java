package com.rxbridge.patient.web;

import com.rxbridge.patient.dto.*;
import com.rxbridge.patient.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/patients/register")
    public LoginResponse register(@Valid @RequestBody PatientRegisterRequest request) {
        return authService.registerPatient(request);
    }

    @PostMapping("/patients/login")
    public LoginResponse loginPatient(@Valid @RequestBody PatientLoginRequest request) {
        return authService.loginPatient(request);
    }

    @PostMapping("/staff/login")
    public LoginResponse loginStaff(@Valid @RequestBody StaffLoginRequest request) {
        return authService.loginStaff(request);
    }
}
