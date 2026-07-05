package com.rxbridge.dispensing.service;

import com.rxbridge.dispensing.domain.DispensingStaffUser;
import com.rxbridge.dispensing.dto.LoginRequest;
import com.rxbridge.dispensing.dto.LoginResponse;
import com.rxbridge.dispensing.repository.DispensingStaffUserRepository;
import com.rxbridge.dispensing.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final DispensingStaffUserRepository staffUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(DispensingStaffUserRepository staffUserRepository,
                        PasswordEncoder passwordEncoder,
                        JwtService jwtService) {
        this.staffUserRepository = staffUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        DispensingStaffUser user = staffUserRepository.findByEmail(request.email())
                .filter(DispensingStaffUser::isActive)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateToken(user.getId().toString(), user.getRole().name());
        return new LoginResponse(token, user.getRole().name(), user.getFullName());
    }
}
