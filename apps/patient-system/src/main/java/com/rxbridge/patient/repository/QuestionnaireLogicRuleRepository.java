package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.QuestionnaireLogicRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuestionnaireLogicRuleRepository extends JpaRepository<QuestionnaireLogicRule, UUID> {
    List<QuestionnaireLogicRule> findByQuestionnaireId(UUID questionnaireId);
}
