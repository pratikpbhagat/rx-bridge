package com.rxbridge.patient.service;

import com.rxbridge.patient.domain.Treatment;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.TreatmentRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TreatmentService {

    private final TreatmentRepository treatmentRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;

    public TreatmentService(TreatmentRepository treatmentRepository, RlsSessionConfigurer rlsSessionConfigurer) {
        this.treatmentRepository = treatmentRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
    }

    @Transactional(readOnly = true)
    public List<Treatment> listActive() {
        rlsSessionConfigurer.applyForCurrentActor();
        return treatmentRepository.findAll().stream().filter(Treatment::isActive).toList();
    }

    @Transactional(readOnly = true)
    public Treatment getBySlug(String slug) {
        rlsSessionConfigurer.applyForCurrentActor();
        return treatmentRepository.findBySlug(slug)
                .orElseThrow(() -> new NotFoundException("Treatment not found: " + slug));
    }

    @Transactional(readOnly = true)
    public Treatment getById(UUID id) {
        rlsSessionConfigurer.applyForCurrentActor();
        return treatmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Treatment not found: " + id));
    }
}
