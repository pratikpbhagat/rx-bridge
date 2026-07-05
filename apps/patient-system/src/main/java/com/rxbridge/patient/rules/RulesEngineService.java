package com.rxbridge.patient.rules;

import com.rxbridge.patient.domain.Consultation;
import com.rxbridge.patient.domain.QuestionnaireLogicRule;
import com.rxbridge.patient.repository.QuestionnaireLogicRuleRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Generic rules engine: evaluates (question, answer) pairs against a
 * questionnaire's questionnaire_logic_rules rows to derive show_question /
 * restrict_treatment / stop_journey actions.
 *
 * Deliberately data-driven — adding or changing clinical branching logic
 * means editing rows in questionnaire_logic_rules (via the admin CMS), never
 * touching this class or adding a per-treatment if/else branch here.
 */
@Service
public class RulesEngineService {

    private final QuestionnaireLogicRuleRepository logicRuleRepository;

    public RulesEngineService(QuestionnaireLogicRuleRepository logicRuleRepository) {
        this.logicRuleRepository = logicRuleRepository;
    }

    public RuleEvaluationResult evaluate(UUID questionnaireId, Map<String, Object> answers) {
        List<QuestionnaireLogicRule> rules = logicRuleRepository.findByQuestionnaireId(questionnaireId);

        String stoppedReason = null;
        boolean restricted = false;
        List<UUID> additionalVisibleQuestionIds = new ArrayList<>();

        for (QuestionnaireLogicRule rule : rules) {
            Object givenAnswer = answers.get(rule.getQuestionId().toString());
            if (givenAnswer == null || !matches(givenAnswer, rule.getAnswerValue())) {
                continue;
            }

            switch (rule.getActionType()) {
                case stop_journey -> stoppedReason = (String) rule.getActionPayload().getOrDefault(
                        "reason", "This journey has been stopped for clinical safety reasons.");
                case restrict_treatment -> restricted = true;
                case show_question -> {
                    Object questionId = rule.getActionPayload().get("questionId");
                    if (questionId != null) {
                        additionalVisibleQuestionIds.add(UUID.fromString(questionId.toString()));
                    }
                }
            }

            if (stoppedReason != null) {
                // A stop_journey verdict is final — no need to evaluate further rules.
                return new RuleEvaluationResult(Consultation.Outcome.stopped, stoppedReason, additionalVisibleQuestionIds);
            }
        }

        Consultation.Outcome outcome = restricted ? Consultation.Outcome.restricted : Consultation.Outcome.proceed;
        return new RuleEvaluationResult(outcome, null, additionalVisibleQuestionIds);
    }

    private boolean matches(Object givenAnswer, String expectedAnswerValue) {
        return String.valueOf(givenAnswer).trim().equalsIgnoreCase(expectedAnswerValue.trim());
    }
}
