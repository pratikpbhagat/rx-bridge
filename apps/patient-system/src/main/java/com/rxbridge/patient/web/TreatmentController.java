package com.rxbridge.patient.web;

import com.rxbridge.patient.dto.QuestionResponse;
import com.rxbridge.patient.dto.QuestionnaireResponse;
import com.rxbridge.patient.dto.TreatmentResponse;
import com.rxbridge.patient.service.QuestionnaireService;
import com.rxbridge.patient.service.TreatmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/treatments")
public class TreatmentController {

    private final TreatmentService treatmentService;
    private final QuestionnaireService questionnaireService;

    public TreatmentController(TreatmentService treatmentService, QuestionnaireService questionnaireService) {
        this.treatmentService = treatmentService;
        this.questionnaireService = questionnaireService;
    }

    @GetMapping
    public List<TreatmentResponse> list() {
        return treatmentService.listActive().stream().map(TreatmentResponse::from).toList();
    }

    @GetMapping("/{slug}")
    public TreatmentResponse getBySlug(@PathVariable String slug) {
        return TreatmentResponse.from(treatmentService.getBySlug(slug));
    }

    @GetMapping("/{slug}/questionnaire")
    public QuestionnaireResponse getQuestionnaire(@PathVariable String slug) {
        var treatment = treatmentService.getBySlug(slug);
        var questionnaire = questionnaireService.getActiveForTreatment(treatment.getId());
        List<QuestionResponse> questions = questionnaireService.getQuestions(questionnaire.getId())
                .stream().map(QuestionResponse::from).toList();
        return new QuestionnaireResponse(questionnaire.getId(), treatment.getId(), questionnaire.getVersion(), questions);
    }
}
