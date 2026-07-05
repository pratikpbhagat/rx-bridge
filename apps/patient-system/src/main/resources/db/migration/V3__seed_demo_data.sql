-- Demo/dev seed data only. Password for all seeded accounts: password123

-- Flyway's own session has no app.current_role set, and RLS is enforced for
-- real now (the app connects as an ordinary, non-superuser role — see
-- infra/patient-db-init/01-create-runtime-role.sh) — so without this, every
-- staff-only-write policy below would reject these seed INSERTs. `false`
-- (session-level, not transaction-local) so it survives regardless of how
-- Flyway batches these statements into transactions.
SELECT set_config('app.current_role', 'DEVELOPER', false);

INSERT INTO staff_users (email, password_hash, full_name, role) VALUES
    ('prescriber@rxbridge.dev', '$2b$12$aHmzpEdKqP2XHYleTYWHrePAxFnjtpdr32JnywdJOH2VbHma0EjNm', 'Priya Prescriber', 'PRESCRIBER'),
    ('manager@rxbridge.dev', '$2b$12$7ds64Se4yqozbSZR3yEGtO7Oy5GKajA9Y8gCfAKdlDjmmqgpzO7Pq', 'Morgan Manager', 'MANAGER'),
    ('developer@rxbridge.dev', '$2b$12$Tkj3/RNZw1nFL.ba83U4VOcEf7l4X/v9swlTVXNTAHkbHMDNhHs0u', 'Dev Ops', 'DEVELOPER');

INSERT INTO patients (id, email, password_hash, name, dob, address, phone, identity_verification_status) VALUES
    ('11111111-1111-1111-1111-111111111111', 'patient@rxbridge.dev', '$2b$12$wKUnGoolsWSQVXK8xjBabeOzPgmQPUVCXgvcbKFj8aHW9P8FsSmYO',
     'Jamie Patient', '1990-05-14', '1 Test Street, London', '+44 7000 000000', 'passed');

-- Treatment 1: Sertraline (subscription-eligible, requires ID check, mandatory re-review each cycle)
INSERT INTO treatments (id, condition_category, name, description, slug, requires_consultation, requires_identity_check,
                        is_subscription_eligible, base_price, billing_interval_days, auto_approve_recurring, is_active)
VALUES ('22222222-2222-2222-2222-222222222222', 'mental_health', 'Sertraline 50mg',
        'Sertraline is an SSRI used to treat anxiety and depression.', 'sertraline-50mg',
        true, true, true, 24.99, 28, false, true);

INSERT INTO questionnaires (id, treatment_id, version, is_active)
VALUES ('33333333-3333-3333-3333-333333333333', '22222222-2222-2222-2222-222222222222', 1, true);

INSERT INTO questionnaire_questions (id, questionnaire_id, question_text, question_type, options, display_order) VALUES
    ('44444444-4444-4444-4444-444444444441', '33333333-3333-3333-3333-333333333333',
     'Have you been diagnosed with any heart conditions?', 'bool', NULL, 1),
    ('44444444-4444-4444-4444-444444444442', '33333333-3333-3333-3333-333333333333',
     'Are you currently taking any MAOIs (monoamine oxidase inhibitors)?', 'bool', NULL, 2),
    ('44444444-4444-4444-4444-444444444443', '33333333-3333-3333-3333-333333333333',
     'How would you describe your mood over the past 2 weeks?', 'single_choice',
     '["Good", "Fair", "Poor", "Very poor"]'::jsonb, 3);

INSERT INTO questionnaire_logic_rules (questionnaire_id, question_id, answer_value, action_type, action_payload) VALUES
    ('33333333-3333-3333-3333-333333333333', '44444444-4444-4444-4444-444444444441', 'true', 'restrict_treatment',
     '{"reason": "Heart conditions require additional prescriber review before this treatment can proceed."}'::jsonb),
    ('33333333-3333-3333-3333-333333333333', '44444444-4444-4444-4444-444444444442', 'true', 'stop_journey',
     '{"reason": "This medication can interact seriously with MAOIs. Please speak to a prescriber directly before proceeding."}'::jsonb);

-- Treatment 2: Sildenafil (one-off only, no ID check)
INSERT INTO treatments (id, condition_category, name, description, slug, requires_consultation, requires_identity_check,
                        is_subscription_eligible, base_price, billing_interval_days, auto_approve_recurring, is_active)
VALUES ('55555555-5555-5555-5555-555555555555', 'sexual_health', 'Sildenafil 50mg',
        'Sildenafil is used to treat erectile dysfunction.', 'sildenafil-50mg',
        true, false, false, 19.99, NULL, false, true);

INSERT INTO questionnaires (id, treatment_id, version, is_active)
VALUES ('66666666-6666-6666-6666-666666666666', '55555555-5555-5555-5555-555555555555', 1, true);

INSERT INTO questionnaire_questions (id, questionnaire_id, question_text, question_type, options, display_order) VALUES
    ('77777777-7777-7777-7777-777777777771', '66666666-6666-6666-6666-666666666666',
     'Are you currently taking nitrates for chest pain?', 'bool', NULL, 1);

INSERT INTO questionnaire_logic_rules (questionnaire_id, question_id, answer_value, action_type, action_payload) VALUES
    ('66666666-6666-6666-6666-666666666666', '77777777-7777-7777-7777-777777777771', 'true', 'stop_journey',
     '{"reason": "Combining this medication with nitrates can cause a dangerous drop in blood pressure. Please speak to a prescriber directly."}'::jsonb);
