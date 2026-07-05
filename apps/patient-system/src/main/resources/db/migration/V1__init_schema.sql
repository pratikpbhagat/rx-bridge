-- RxBridge Patient/Prescribing System — initial schema (Section 2 of the architecture doc)

CREATE TABLE patients (
    id                            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email                         VARCHAR(255) NOT NULL UNIQUE,
    password_hash                 VARCHAR(255) NOT NULL,
    name                          VARCHAR(255) NOT NULL,
    dob                           DATE NOT NULL,
    address                       TEXT, -- field-level encryption at rest is an infra/KMS concern, out of scope for this reference build
    phone                         VARCHAR(32),
    identity_verification_status  VARCHAR(32) NOT NULL DEFAULT 'not_started'
                                  CHECK (identity_verification_status IN ('not_started', 'pending', 'passed', 'failed')),
    anonymized_at                 TIMESTAMPTZ, -- set by the GDPR soft-anonymization pathway; NULL = active record
    created_at                    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE staff_users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(255) NOT NULL,
    role          VARCHAR(32) NOT NULL CHECK (role IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER')),
    active        BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE treatments (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    condition_category        VARCHAR(128) NOT NULL,
    name                      VARCHAR(255) NOT NULL,
    description               TEXT NOT NULL,
    slug                      VARCHAR(255) NOT NULL UNIQUE,
    requires_consultation     BOOLEAN NOT NULL DEFAULT TRUE,
    requires_identity_check   BOOLEAN NOT NULL DEFAULT FALSE,
    is_subscription_eligible  BOOLEAN NOT NULL DEFAULT FALSE,
    base_price                NUMERIC(10, 2) NOT NULL,
    billing_interval_days     INTEGER, -- NULL for one-off-only treatments
    auto_approve_recurring    BOOLEAN NOT NULL DEFAULT FALSE, -- clinical policy: auto-approve within prescriber-set parameters vs. mandatory re-review each cycle
    is_active                 BOOLEAN NOT NULL DEFAULT TRUE,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE questionnaires (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    treatment_id  UUID NOT NULL REFERENCES treatments(id),
    version       INTEGER NOT NULL,
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (treatment_id, version)
);

CREATE TABLE questionnaire_questions (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    questionnaire_id  UUID NOT NULL REFERENCES questionnaires(id),
    question_text     TEXT NOT NULL,
    question_type     VARCHAR(32) NOT NULL CHECK (question_type IN ('text', 'bool', 'single_choice', 'multi_choice', 'number')),
    options           JSONB, -- e.g. ["Yes", "No"] for choice types
    display_order     INTEGER NOT NULL DEFAULT 0
);

-- Branching logic stored as data, not code: (question, answer) -> action.
-- Evaluated by a generic rules engine so clinicians can change logic via the
-- admin CMS without a developer touching per-treatment if/else branches.
CREATE TABLE questionnaire_logic_rules (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    questionnaire_id  UUID NOT NULL REFERENCES questionnaires(id),
    question_id       UUID NOT NULL REFERENCES questionnaire_questions(id),
    answer_value      TEXT NOT NULL,
    action_type       VARCHAR(32) NOT NULL CHECK (action_type IN ('show_question', 'restrict_treatment', 'stop_journey')),
    action_payload    JSONB NOT NULL -- e.g. {"reason": "..."} or {"questionId": "..."}
);

CREATE TABLE consultations (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id                UUID NOT NULL REFERENCES patients(id),
    treatment_id              UUID NOT NULL REFERENCES treatments(id),
    questionnaire_version_id  UUID NOT NULL REFERENCES questionnaires(id), -- immutable reference to the exact version used
    answers                   JSONB NOT NULL, -- full response set, preserved verbatim
    outcome                   VARCHAR(16) NOT NULL CHECK (outcome IN ('proceed', 'restricted', 'stopped')),
    stopped_reason            TEXT,
    created_via               VARCHAR(32) NOT NULL DEFAULT 'patient_web' CHECK (created_via IN ('patient_web', 'internal_tool')),
    created_by_staff_id       UUID REFERENCES staff_users(id), -- set only when created_via = 'internal_tool'
    submitted_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE consultation_notes (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    consultation_id       UUID NOT NULL REFERENCES consultations(id),
    auto_drafted_text     TEXT NOT NULL, -- template-based summarization of answers, never free-generated
    prescriber_edited_text TEXT,
    edited_by             UUID REFERENCES staff_users(id),
    edited_at             TIMESTAMPTZ
);

CREATE TABLE subscriptions (
    id                            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id                    UUID NOT NULL REFERENCES patients(id),
    treatment_id                  UUID NOT NULL REFERENCES treatments(id),
    originating_consultation_id   UUID NOT NULL REFERENCES consultations(id), -- carried onto each cycle-generated prescriptions row (FK there is NOT NULL)
    status                        VARCHAR(16) NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'paused', 'cancelled')),
    billing_interval_days         INTEGER NOT NULL,
    current_dosage_instructions   TEXT NOT NULL, -- the only "clinically adjustable" field; never edited directly, only via subscription_adjustment_requests
    next_issue_date               DATE NOT NULL,
    stripe_subscription_id        VARCHAR(128),
    created_at                    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE prescriptions (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id             UUID NOT NULL REFERENCES patients(id),
    consultation_id        UUID NOT NULL REFERENCES consultations(id),
    prescriber_id          UUID REFERENCES staff_users(id),
    treatment_id           UUID NOT NULL REFERENCES treatments(id),
    subscription_id        UUID REFERENCES subscriptions(id), -- set when this prescription was generated by a recurring billing cycle
    status                 VARCHAR(16) NOT NULL DEFAULT 'pending_review'
                           CHECK (status IN ('pending_review', 'approved', 'rejected', 'on_hold')),
    dosage_instructions    TEXT NOT NULL,
    approved_at            TIMESTAMPTZ,
    rejected_reason        TEXT,
    created_via            VARCHAR(32) NOT NULL DEFAULT 'patient_web' CHECK (created_via IN ('patient_web', 'internal_tool', 'recurring_billing')),
    created_by_staff_id    UUID REFERENCES staff_users(id),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now()
    -- Deliberately one row per issue: a subscription's Nth cycle gets its own
    -- prescriptions row referencing the dosage in force at that moment, never
    -- a reused/updated row from a prior cycle.
);

CREATE TABLE subscription_adjustment_requests (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subscription_id         UUID NOT NULL REFERENCES subscriptions(id),
    requested_by_patient_id UUID REFERENCES patients(id),
    requested_by_staff_id   UUID REFERENCES staff_users(id),
    requested_change        TEXT NOT NULL,
    status                  VARCHAR(16) NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'approved', 'rejected')),
    reviewed_by             UUID REFERENCES staff_users(id),
    reviewed_at             TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (requested_by_patient_id IS NOT NULL OR requested_by_staff_id IS NOT NULL)
);

CREATE TABLE orders (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    prescription_id             UUID NOT NULL UNIQUE REFERENCES prescriptions(id), -- one-to-one: each issue = its own order
    patient_id                  UUID NOT NULL REFERENCES patients(id),
    status                      VARCHAR(16) NOT NULL DEFAULT 'pending_payment'
                                CHECK (status IN ('pending_payment', 'paid', 'failed', 'refunded')),
    total_amount                NUMERIC(10, 2) NOT NULL,
    stripe_payment_intent_id    VARCHAR(128),
    stripe_checkout_session_id  VARCHAR(128),
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE identity_verifications (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id            UUID NOT NULL REFERENCES patients(id),
    verification_type     VARCHAR(32) NOT NULL CHECK (verification_type IN ('document', 'liveness_check')),
    provider_reference_id VARCHAR(255) NOT NULL, -- pointer only; provider holds the actual document/biometric data
    status                VARCHAR(16) NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'passed', 'failed')),
    provider              VARCHAR(64) NOT NULL,
    verified_at           TIMESTAMPTZ
);

CREATE TABLE messages (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id       UUID NOT NULL REFERENCES patients(id),
    staff_id         UUID REFERENCES staff_users(id),
    consultation_id  UUID REFERENCES consultations(id),
    prescription_id  UUID REFERENCES prescriptions(id),
    sender_type      VARCHAR(16) NOT NULL CHECK (sender_type IN ('patient', 'staff', 'system')),
    body             TEXT NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    read_at          TIMESTAMPTZ
);

CREATE TABLE audit_log (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id       VARCHAR(128) NOT NULL,
    actor_role     VARCHAR(32) NOT NULL,
    action         VARCHAR(64) NOT NULL,
    entity_type    VARCHAR(64) NOT NULL,
    entity_id      VARCHAR(128) NOT NULL,
    before_state   JSONB,
    after_state    JSONB,
    "timestamp"    TIMESTAMPTZ NOT NULL DEFAULT now(),
    ip_address     VARCHAR(64)
);

CREATE TABLE access_log (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id      VARCHAR(128),
    actor_role    VARCHAR(32),
    method        VARCHAR(8) NOT NULL,
    path          VARCHAR(512) NOT NULL,
    status_code   INTEGER,
    ip_address    VARCHAR(64),
    "timestamp"   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_consultations_patient_treatment ON consultations(patient_id, treatment_id);
CREATE INDEX idx_prescriptions_status ON prescriptions(status);
CREATE INDEX idx_prescriptions_patient ON prescriptions(patient_id);
CREATE INDEX idx_subscriptions_patient ON subscriptions(patient_id);
CREATE INDEX idx_messages_patient ON messages(patient_id);
CREATE INDEX idx_audit_log_entity ON audit_log(entity_type, entity_id);
CREATE INDEX idx_questionnaire_questions_questionnaire ON questionnaire_questions(questionnaire_id);
CREATE INDEX idx_logic_rules_question ON questionnaire_logic_rules(question_id);
