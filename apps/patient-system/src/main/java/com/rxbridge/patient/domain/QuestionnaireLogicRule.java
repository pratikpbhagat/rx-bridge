package com.rxbridge.patient.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "questionnaire_logic_rules")
@Getter
@Setter
@NoArgsConstructor
public class QuestionnaireLogicRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "questionnaire_id", nullable = false)
    private UUID questionnaireId;

    @Column(name = "question_id", nullable = false)
    private UUID questionId;

    @Column(name = "answer_value", nullable = false)
    private String answerValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false)
    private ActionType actionType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "action_payload", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> actionPayload;

    public enum ActionType {
        show_question, restrict_treatment, stop_journey
    }
}
