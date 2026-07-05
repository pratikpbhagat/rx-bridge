-- Row-Level Security: DB-layer backstop behind Spring Security's checks
-- (Section 5). The app sets `app.current_role` / `app.current_actor_id`
-- session GUCs per-transaction (see RlsSessionConfigurer). Staff roles
-- (PRESCRIBER/MANAGER/DEVELOPER) and the internal SERVICE principal see
-- everything; PATIENT sees only rows tied to their own patient_id.
--
-- FORCE is required because the application connects as the table owner in
-- this single-role local setup; without FORCE, RLS is bypassed for owners.

-- Catalog data (treatments/questionnaires/questions/rules): publicly
-- readable (patients browse anonymously before login), writable only by
-- clinical/admin staff.

ALTER TABLE treatments ENABLE ROW LEVEL SECURITY;
ALTER TABLE treatments FORCE ROW LEVEL SECURITY;
CREATE POLICY treatments_read_all ON treatments FOR SELECT USING (true);
CREATE POLICY treatments_write_staff ON treatments FOR ALL
    USING (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'))
    WITH CHECK (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'));

ALTER TABLE questionnaires ENABLE ROW LEVEL SECURITY;
ALTER TABLE questionnaires FORCE ROW LEVEL SECURITY;
CREATE POLICY questionnaires_read_all ON questionnaires FOR SELECT USING (true);
CREATE POLICY questionnaires_write_staff ON questionnaires FOR ALL
    USING (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'))
    WITH CHECK (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'));

ALTER TABLE questionnaire_questions ENABLE ROW LEVEL SECURITY;
ALTER TABLE questionnaire_questions FORCE ROW LEVEL SECURITY;
CREATE POLICY questionnaire_questions_read_all ON questionnaire_questions FOR SELECT USING (true);
CREATE POLICY questionnaire_questions_write_staff ON questionnaire_questions FOR ALL
    USING (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'))
    WITH CHECK (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'));

ALTER TABLE questionnaire_logic_rules ENABLE ROW LEVEL SECURITY;
ALTER TABLE questionnaire_logic_rules FORCE ROW LEVEL SECURITY;
CREATE POLICY logic_rules_read_all ON questionnaire_logic_rules FOR SELECT USING (true);
CREATE POLICY logic_rules_write_staff ON questionnaire_logic_rules FOR ALL
    USING (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'))
    WITH CHECK (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'));

-- Staff directory: staff-only visibility, EXCEPT SELECT-by-email must also
-- work anonymously — a staff member logging in has no JWT yet, and the login
-- flow needs to read their row (by exact email) to verify the password. This
-- is the one deliberate anonymous-read carve-out, narrow because the app
-- only ever queries this table anonymously via findByEmail (exact match),
-- never a listing/browse endpoint.
ALTER TABLE staff_users ENABLE ROW LEVEL SECURITY;
ALTER TABLE staff_users FORCE ROW LEVEL SECURITY;
CREATE POLICY staff_users_read ON staff_users FOR SELECT
    USING (current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'ANONYMOUS'));
CREATE POLICY staff_users_write_staff ON staff_users FOR ALL
    USING (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'))
    WITH CHECK (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'));

-- Patients: a patient may only see/update their own row; staff see all.
-- Registration itself happens anonymously (no JWT exists yet), so INSERT is
-- allowed for anyone — this is the one deliberately public write path.
ALTER TABLE patients ENABLE ROW LEVEL SECURITY;
ALTER TABLE patients FORCE ROW LEVEL SECURITY;
CREATE POLICY patients_insert_anyone ON patients FOR INSERT WITH CHECK (true);
-- SELECT also allows ANONYMOUS: same login-lookup-by-email justification as
-- staff_users above (findByEmail is the only anonymous access path here).
CREATE POLICY patients_select_self_or_staff ON patients FOR SELECT
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'ANONYMOUS')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND id = current_setting('app.current_actor_id', true)::uuid)
    );
CREATE POLICY patients_update_self_or_staff ON patients FOR UPDATE
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND id = current_setting('app.current_actor_id', true)::uuid)
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND id = current_setting('app.current_actor_id', true)::uuid)
    );

-- Direct patient_id-owned clinical tables.
ALTER TABLE consultations ENABLE ROW LEVEL SECURITY;
ALTER TABLE consultations FORCE ROW LEVEL SECURITY;
CREATE POLICY consultations_self_or_staff ON consultations
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    );

ALTER TABLE prescriptions ENABLE ROW LEVEL SECURITY;
ALTER TABLE prescriptions FORCE ROW LEVEL SECURITY;
CREATE POLICY prescriptions_self_or_staff ON prescriptions
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    );

ALTER TABLE subscriptions ENABLE ROW LEVEL SECURITY;
ALTER TABLE subscriptions FORCE ROW LEVEL SECURITY;
CREATE POLICY subscriptions_self_or_staff ON subscriptions
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    );

ALTER TABLE orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders FORCE ROW LEVEL SECURITY;
CREATE POLICY orders_self_or_staff ON orders
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    );

ALTER TABLE identity_verifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE identity_verifications FORCE ROW LEVEL SECURITY;
CREATE POLICY identity_verifications_self_or_staff ON identity_verifications
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    );

ALTER TABLE messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE messages FORCE ROW LEVEL SECURITY;
CREATE POLICY messages_self_or_staff ON messages
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND patient_id = current_setting('app.current_actor_id', true)::uuid)
    );

-- Tables without a direct patient_id column: scope via a subquery to the parent.
ALTER TABLE consultation_notes ENABLE ROW LEVEL SECURITY;
ALTER TABLE consultation_notes FORCE ROW LEVEL SECURITY;
-- WITH CHECK deliberately mirrors USING: the auto-drafted note is inserted
-- at consultation-submission time by the PATIENT's own request (see
-- ConsultationService), not just edited later by staff — the app layer
-- (no patient-facing note-edit endpoint exists) is what actually prevents a
-- patient from rewriting prescriber_edited_text; this policy is only the
-- DB-layer backstop for "touches your own consultation's note".
CREATE POLICY consultation_notes_self_or_staff ON consultation_notes
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND EXISTS (
            SELECT 1 FROM consultations c
            WHERE c.id = consultation_notes.consultation_id
              AND c.patient_id = current_setting('app.current_actor_id', true)::uuid
        ))
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND EXISTS (
            SELECT 1 FROM consultations c
            WHERE c.id = consultation_notes.consultation_id
              AND c.patient_id = current_setting('app.current_actor_id', true)::uuid
        ))
    );

ALTER TABLE subscription_adjustment_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE subscription_adjustment_requests FORCE ROW LEVEL SECURITY;
CREATE POLICY adjustment_requests_self_or_staff ON subscription_adjustment_requests
    USING (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND EXISTS (
            SELECT 1 FROM subscriptions s
            WHERE s.id = subscription_adjustment_requests.subscription_id
              AND s.patient_id = current_setting('app.current_actor_id', true)::uuid
        ))
    )
    WITH CHECK (
        current_setting('app.current_role', true) IN ('PRESCRIBER', 'MANAGER', 'DEVELOPER', 'SERVICE', 'SYSTEM')
        OR (current_setting('app.current_role', true) = 'PATIENT' AND EXISTS (
            SELECT 1 FROM subscriptions s
            WHERE s.id = subscription_adjustment_requests.subscription_id
              AND s.patient_id = current_setting('app.current_actor_id', true)::uuid
        ))
    );

-- Audit/access logs: staff-only visibility (write access happens through the
-- app's service-level identity, which always runs as an authenticated role).
ALTER TABLE audit_log ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_log FORCE ROW LEVEL SECURITY;
CREATE POLICY audit_log_staff_read ON audit_log FOR SELECT
    USING (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'));
-- Any insert is allowed: AuditService is the sole writer, called
-- deliberately by the app at meaningful mutation points — including
-- legitimately-anonymous ones like patient self-registration (rejecting
-- ANONYMOUS here would break that audit call and roll back the whole
-- registration transaction). Read-side staff-only restriction above is
-- what actually protects confidentiality.
CREATE POLICY audit_log_insert_any ON audit_log FOR INSERT WITH CHECK (true);

ALTER TABLE access_log ENABLE ROW LEVEL SECURITY;
ALTER TABLE access_log FORCE ROW LEVEL SECURITY;
CREATE POLICY access_log_staff_read ON access_log FOR SELECT
    USING (current_setting('app.current_role', true) IN ('MANAGER', 'DEVELOPER'));
CREATE POLICY access_log_insert_any ON access_log FOR INSERT WITH CHECK (true);
