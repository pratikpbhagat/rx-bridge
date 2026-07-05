package com.rxbridge.patient.rules;

import com.rxbridge.patient.domain.Consultation;
import com.rxbridge.patient.domain.QuestionnaireLogicRule;
import com.rxbridge.patient.repository.QuestionnaireLogicRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class RulesEngineServiceTest {

    private final QuestionnaireLogicRuleRepository ruleRepository = Mockito.mock(QuestionnaireLogicRuleRepository.class);
    private RulesEngineService rulesEngineService;

    private UUID questionnaireId;
    private UUID heartConditionQuestionId;
    private UUID maoiQuestionId;

    @BeforeEach
    void setUp() {
        rulesEngineService = new RulesEngineService(ruleRepository);
        questionnaireId = UUID.randomUUID();
        heartConditionQuestionId = UUID.randomUUID();
        maoiQuestionId = UUID.randomUUID();

        QuestionnaireLogicRule restrictRule = new QuestionnaireLogicRule();
        restrictRule.setQuestionnaireId(questionnaireId);
        restrictRule.setQuestionId(heartConditionQuestionId);
        restrictRule.setAnswerValue("true");
        restrictRule.setActionType(QuestionnaireLogicRule.ActionType.restrict_treatment);
        restrictRule.setActionPayload(Map.of("reason", "Heart conditions require additional review."));

        QuestionnaireLogicRule stopRule = new QuestionnaireLogicRule();
        stopRule.setQuestionnaireId(questionnaireId);
        stopRule.setQuestionId(maoiQuestionId);
        stopRule.setAnswerValue("true");
        stopRule.setActionType(QuestionnaireLogicRule.ActionType.stop_journey);
        stopRule.setActionPayload(Map.of("reason", "MAOI interaction risk."));

        when(ruleRepository.findByQuestionnaireId(questionnaireId)).thenReturn(List.of(restrictRule, stopRule));
    }

    @Test
    void noRulesTriggered_yieldsProceed() {
        Map<String, Object> answers = Map.of(
                heartConditionQuestionId.toString(), "false",
                maoiQuestionId.toString(), "false");

        RuleEvaluationResult result = rulesEngineService.evaluate(questionnaireId, answers);

        assertThat(result.outcome()).isEqualTo(Consultation.Outcome.proceed);
        assertThat(result.stoppedReason()).isNull();
    }

    @Test
    void restrictTreatmentRuleTriggered_yieldsRestricted() {
        Map<String, Object> answers = Map.of(
                heartConditionQuestionId.toString(), "true",
                maoiQuestionId.toString(), "false");

        RuleEvaluationResult result = rulesEngineService.evaluate(questionnaireId, answers);

        assertThat(result.outcome()).isEqualTo(Consultation.Outcome.restricted);
    }

    @Test
    void stopJourneyRuleTriggered_yieldsStoppedWithReasonAndShortCircuits() {
        Map<String, Object> answers = Map.of(
                heartConditionQuestionId.toString(), "true",
                maoiQuestionId.toString(), "true");

        RuleEvaluationResult result = rulesEngineService.evaluate(questionnaireId, answers);

        assertThat(result.outcome()).isEqualTo(Consultation.Outcome.stopped);
        assertThat(result.stoppedReason()).isEqualTo("MAOI interaction risk.");
    }

    @Test
    void answerMatchingIsCaseInsensitiveAndTrims() {
        Map<String, Object> answers = Map.of(
                heartConditionQuestionId.toString(), " True ",
                maoiQuestionId.toString(), "false");

        RuleEvaluationResult result = rulesEngineService.evaluate(questionnaireId, answers);

        assertThat(result.outcome()).isEqualTo(Consultation.Outcome.restricted);
    }

    @Test
    void missingAnswerForAQuestionIsSimplySkipped() {
        Map<String, Object> answers = Map.of(maoiQuestionId.toString(), "false");

        RuleEvaluationResult result = rulesEngineService.evaluate(questionnaireId, answers);

        assertThat(result.outcome()).isEqualTo(Consultation.Outcome.proceed);
    }
}
