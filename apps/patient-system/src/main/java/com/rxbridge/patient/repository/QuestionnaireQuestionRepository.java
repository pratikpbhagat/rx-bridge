package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.QuestionnaireQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuestionnaireQuestionRepository extends JpaRepository<QuestionnaireQuestion, UUID> {
    List<QuestionnaireQuestion> findByQuestionnaireIdOrderByDisplayOrderAsc(UUID questionnaireId);
}
