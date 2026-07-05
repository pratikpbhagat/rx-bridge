package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.domain.Consultation;
import com.rxbridge.patient.domain.ConsultationNote;
import com.rxbridge.patient.domain.Questionnaire;
import com.rxbridge.patient.domain.QuestionnaireQuestion;
import com.rxbridge.patient.repository.ConsultationNoteRepository;
import com.rxbridge.patient.repository.ConsultationRepository;
import com.rxbridge.patient.repository.QuestionnaireQuestionRepository;
import com.rxbridge.patient.rules.RuleEvaluationResult;
import com.rxbridge.patient.rules.RulesEngineService;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ConsultationService {

    private final ConsultationRepository consultationRepository;
    private final ConsultationNoteRepository consultationNoteRepository;
    private final QuestionnaireQuestionRepository questionRepository;
    private final QuestionnaireService questionnaireService;
    private final RulesEngineService rulesEngineService;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public ConsultationService(ConsultationRepository consultationRepository,
                                ConsultationNoteRepository consultationNoteRepository,
                                QuestionnaireQuestionRepository questionRepository,
                                QuestionnaireService questionnaireService,
                                RulesEngineService rulesEngineService,
                                RlsSessionConfigurer rlsSessionConfigurer,
                                AuditService auditService) {
        this.consultationRepository = consultationRepository;
        this.consultationNoteRepository = consultationNoteRepository;
        this.questionRepository = questionRepository;
        this.questionnaireService = questionnaireService;
        this.rulesEngineService = rulesEngineService;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public ConsultationResult submit(UUID patientId, UUID treatmentId, Map<String, Object> answers,
                                      Consultation.CreatedVia createdVia, UUID createdByStaffId) {
        rlsSessionConfigurer.applyForCurrentActor();

        Questionnaire questionnaire = questionnaireService.getActiveForTreatment(treatmentId);
        RuleEvaluationResult evaluation = rulesEngineService.evaluate(questionnaire.getId(), answers);

        Consultation consultation = new Consultation();
        consultation.setPatientId(patientId);
        consultation.setTreatmentId(treatmentId);
        consultation.setQuestionnaireVersionId(questionnaire.getId());
        consultation.setAnswers(answers);
        consultation.setOutcome(evaluation.outcome());
        consultation.setStoppedReason(evaluation.stoppedReason());
        consultation.setCreatedVia(createdVia);
        consultation.setCreatedByStaffId(createdByStaffId);
        consultation = consultationRepository.save(consultation);

        auditService.log("CONSULTATION_SUBMITTED", "consultation", consultation.getId().toString(), null,
                Map.of("outcome", consultation.getOutcome().name(), "treatmentId", treatmentId.toString()));

        ConsultationNote note = null;
        if (evaluation.outcome() != Consultation.Outcome.stopped) {
            note = generateAutoDraftedNote(consultation, questionnaire.getId(), answers);
        }

        return new ConsultationResult(consultation, note, evaluation.additionalVisibleQuestionIds());
    }

    private ConsultationNote generateAutoDraftedNote(Consultation consultation, UUID questionnaireId, Map<String, Object> answers) {
        List<QuestionnaireQuestion> questions = questionRepository.findByQuestionnaireIdOrderByDisplayOrderAsc(questionnaireId);

        StringBuilder text = new StringBuilder("Consultation summary (auto-generated from patient answers):\n\n");
        for (QuestionnaireQuestion q : questions) {
            Object answer = answers.get(q.getId().toString());
            if (answer == null) {
                continue;
            }
            text.append("- ").append(q.getQuestionText()).append(" -> ").append(answer).append("\n");
        }

        ConsultationNote note = new ConsultationNote();
        note.setConsultationId(consultation.getId());
        note.setAutoDraftedText(text.toString());
        return consultationNoteRepository.save(note);
    }

    public record ConsultationResult(Consultation consultation, ConsultationNote note, List<UUID> additionalVisibleQuestionIds) {
    }
}
