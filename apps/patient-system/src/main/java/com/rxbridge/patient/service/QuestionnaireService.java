package com.rxbridge.patient.service;

import com.rxbridge.patient.domain.Questionnaire;
import com.rxbridge.patient.domain.QuestionnaireQuestion;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.QuestionnaireQuestionRepository;
import com.rxbridge.patient.repository.QuestionnaireRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class QuestionnaireService {

    private final QuestionnaireRepository questionnaireRepository;
    private final QuestionnaireQuestionRepository questionRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;

    public QuestionnaireService(QuestionnaireRepository questionnaireRepository,
                                 QuestionnaireQuestionRepository questionRepository,
                                 RlsSessionConfigurer rlsSessionConfigurer) {
        this.questionnaireRepository = questionnaireRepository;
        this.questionRepository = questionRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
    }

    @Transactional(readOnly = true)
    public Questionnaire getActiveForTreatment(UUID treatmentId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return questionnaireRepository.findByTreatmentIdAndActiveTrue(treatmentId)
                .orElseThrow(() -> new NotFoundException("No active questionnaire for treatment: " + treatmentId));
    }

    @Transactional(readOnly = true)
    public List<QuestionnaireQuestion> getQuestions(UUID questionnaireId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return questionRepository.findByQuestionnaireIdOrderByDisplayOrderAsc(questionnaireId);
    }
}
