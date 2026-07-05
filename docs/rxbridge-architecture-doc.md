# RxBridge — Online Private Prescribing Platform (Reference Architecture)

A generalized reference architecture for a regulated online prescribing pharmacy — patient consultation, prescriber review, clinically-adjustable subscriptions, and a decoupled dispensing backend. Built as an original design pattern for this category of platform, not a reproduction of any specific company's confidential spec (which this kind of brief explicitly keeps under NDA).

**Clinical content boundary:** everything below is systems/software architecture. The actual clinical logic — which questions the consultation asks, what answers restrict which treatments, dosing adjustment rules — must be authored and owned by your licensed prescribers/clinical governance team. The architecture is designed so that logic is *configurable data*, not hardcoded, precisely so clinicians can own and change it without needing a developer in the loop for every clinical policy update.

---

## 1. The Core Architectural Decision: Two Decoupled Systems

This is the single most important design choice in the whole brief, and it's explicitly asked for — worth designing deliberately rather than as an afterthought.

**Patient/Prescribing System** (patient-facing storefront, consultation engine, prescriber review, subscription management) and **Dispensing System** (label generation, invoicing, courier integration, inventory) are built and deployed as **separate services, communicating over a versioned internal API**, not as modules within one monolith.

**Why this split, specifically:**
- These two halves have genuinely different consistency/availability needs — a patient completing a consultation at 2am shouldn't be affected by a dispensing-system deployment or a courier API outage, and vice versa
- They have different compliance surfaces — the dispensing side deals with physical inventory/logistics, the patient side deals with clinical/personal data; keeping them separate makes access control and audit scoping cleaner (a courier integration bug can't leak into patient consultation data)
- It directly matches the brief's own stated operational reality ("prescribing and dispensing run as distinct processes") — the software architecture should mirror the actual business process boundary, which is a real system-design principle (Conway's Law working *for* you rather than against you)
- It allows independent scaling and independent technology choices later if needed, without a rewrite

**The API contract between them is the one thing that must be rock-solid from day one** — versioned, documented (OpenAPI), and treated as a real product interface, not an internal implementation detail that's free to break.

```
┌─────────────────────────────────┐         ┌──────────────────────────────┐
│   PATIENT / PRESCRIBING SYSTEM   │         │      DISPENSING SYSTEM        │
│                                    │         │                                │
│  - Patient storefront             │         │  - Label generation           │
│  - Consultation questionnaire      │         │  - Invoicing                  │
│    engine (adaptive logic)         │────────▶│  - Courier API integration    │
│  - Prescriber review/approval      │  API    │  - Inventory management       │
│  - Subscription management         │◀────────│  - Dispatch tracking          │
│  - Patient account portal          │         │                                │
│  - Prescriber messaging            │         │                                │
└─────────────────────────────────┘         └──────────────────────────────┘
              │                                              │
              ▼                                              ▼
      Patient/Clinical DB                          Dispensing/Logistics DB
      (strictly access-controlled,                 (separate access scope,
       clinical audit trail)                        different staff roles)
```

---

## 2. Data Model

### Patient/Prescribing Side

#### `patients`
- id, email, name, dob, address (encrypted at rest), phone, identity_verification_status, created_at

#### `treatments`
- id, condition_category, name, description, requires_consultation (always true per the brief's model, but explicit), requires_identity_check (boolean — configurable per treatment per the brief), is_subscription_eligible, base_price, is_active

#### `questionnaires`
- id, treatment_id (FK, or condition-level if shared across treatments), version, is_active
- **versioned, not edited in place** — once a questionnaire version has been used for any consultation, it's immutable; changes create a new version. This matters enormously for a regulated business: if a patient is later reviewed or a complaint arises, you need to know *exactly* what questions and logic were live at the time of their consultation, not the current version

#### `questionnaire_questions` / `questionnaire_logic_rules`
- Questions stored as structured data (question text, type, options) with **branching logic stored as rules**, not code — e.g. a rule engine table: `(question_id, answer_value, action)` where action is `show_question(x)` / `restrict_treatment(y)` / `stop_journey(reason)`
- This is the key technical decision supporting "clinicians can update logic without a developer": a rules table editable via the admin CMS, evaluated by a generic rules engine, rather than if/else branching logic hardcoded per treatment

#### `consultations`
- id, patient_id (FK), treatment_id (FK), questionnaire_version_id (FK, immutable reference), answers (jsonb, full response set preserved verbatim), outcome (proceed/restricted/stopped), stopped_reason (nullable), submitted_at

#### `consultation_notes` (auto-drafted, prescriber-editable)
- id, consultation_id (FK), auto_drafted_text (generated from questionnaire answers via a template — not free-generated clinical text, template-based summarization of what the patient answered), prescriber_edited_text (nullable — prescriber's final version), edited_by (FK), edited_at

#### `prescriptions`
- id, patient_id (FK), consultation_id (FK), prescriber_id (FK), treatment_id (FK), status (pending_review/approved/rejected/on_hold), dosage_instructions, approved_at (nullable), rejected_reason (nullable)
- **one row per issue**, per the brief's explicit requirement — a recurring subscription generates a *new* `prescriptions` row for each cycle, never reuses one

#### `subscriptions`
- id, patient_id (FK), treatment_id (FK), status (active/paused/cancelled), billing_interval, current_dosage_instructions (mutable — this is the "clinically adjustable" part), next_issue_date

#### `subscription_adjustment_requests`
- id, subscription_id (FK), requested_by (patient or prescriber), requested_change (text/structured), status (pending/approved/rejected), reviewed_by (FK prescriber, nullable), reviewed_at
- Every dosage/frequency change goes through this table — an auditable request→review→applied trail, never a silent direct edit to the subscription, since "who changed this patient's dosage and on what basis" must always be reconstructable

#### `orders`
- id, prescription_id (FK, one-to-one — reinforcing "each issue = its own prescription and order"), patient_id (FK), status, total_amount, created_at

#### `identity_verifications`
- id, patient_id (FK), verification_type (document/liveness_check), provider_reference_id, status, verified_at, provider (the third-party API name)

#### `audit_log` (this table matters as much as any feature — see Section 5)
- id, actor_id, actor_role, action, entity_type, entity_id, before_state (jsonb, nullable), after_state (jsonb, nullable), timestamp, ip_address

### Dispensing Side (separate database/service)

#### `dispensing_orders` (mirrors `orders` via the API contract, not a shared table)
- id, external_order_reference (the patient-side order ID, received via API — not a foreign key across databases), status, received_at

#### `labels`
- id, dispensing_order_id (FK), label_data (structured), generated_at, printed_at (nullable)

#### `dispatches`
- id, dispensing_order_id (FK), courier, tracking_number, dispatched_at, delivery_status

#### `inventory`
- id, sku, quantity_on_hand, reorder_threshold

---

## 3. Key Workflows

### 3.1 Consultation → Prescribing Checkpoint (the "not a standard add-to-basket flow")
1. Patient browses `treatments` (public, SEO-indexed pages)
2. Selects a treatment → **must complete `questionnaires` for that treatment before any checkout is possible** — enforce this server-side (never trust a client-side gate alone), by making treatment selection/checkout endpoints require a `consultations` row with `outcome = proceed` for that patient+treatment
3. Rules engine evaluates answers as they're submitted — can restrict treatment options or stop the journey entirely, with the `stopped_reason` shown to the patient in appropriate, non-alarming clinical-safety language (content written by clinical team, not the dev team)
4. On `proceed`, patient proceeds to treatment selection/checkout
5. Auto-drafted consultation notes generated from `answers` via a template (Section 2) — queued for prescriber review, not sent live to the patient
6. Order/payment captured, but **prescription remains `pending_review`** until a prescriber approves — nothing dispenses on payment alone

### 3.2 Prescriber Review & Approval
- Prescriber dashboard: review queue of `pending_review` prescriptions, sorted by submission time (or triage priority if the brief's later clinical spec requires it)
- Prescriber views auto-drafted notes (editable), full consultation answers, patient history if returning
- Approve → prescription becomes `approved`, API call notifies the Dispensing System an order is ready to fulfill
- Reject/hold → patient notified via in-platform messaging (not just email, per the brief's "in-platform patient messaging" requirement), with a reason

### 3.3 Clinically-Adjustable Subscriptions (the most distinctive requirement in this brief)
- A subscription's `current_dosage_instructions` is never edited directly by anyone — all changes flow through `subscription_adjustment_requests`
- Patient-initiated request (e.g. "I want to reduce my dose") → prescriber reviews → approves (updates `subscriptions.current_dosage_instructions`) or rejects with reason
- **Each billing cycle generates a fresh `prescriptions` row** referencing the subscription's *current* dosage at generation time — this is what makes "each recurring issue is its own prescription" actually correct: if dosage changed between cycle 3 and cycle 4, cycle 4's prescription reflects the new dosage, and cycle 3's historical prescription record is untouched
- Recurring billing (Stripe or similar) triggers issue generation, which triggers a **new** prescriber review checkpoint if your clinical policy requires re-approval each cycle, or auto-approves within prescriber-set parameters if policy allows — this policy choice belongs to your clinical/compliance team, not a technical default; build it as configurable per treatment

### 3.4 Internal Staff Order Creation (bypass-normal-flow tool)
- A separate internal tool, restricted to staff roles, allowing manual creation of a `consultations` + `prescriptions` + `orders` chain for patients handled outside the normal website flow (e.g. phone consultations, exceptional cases)
- Still writes through the same tables and audit log — "created outside the normal flow" should be a flag/field (`created_via = 'internal_tool'`, `created_by = staff_id`), not a parallel, unaudited path

---

## 4. Identity & Age Verification

- Third-party document/ID verification API (e.g. Onfido, Yoti, or similar UK-focused providers) integrated at account creation and/or checkout, configurable per treatment (`treatments.requires_identity_check`)
- Live photo/video identity check likewise provider-integrated, triggered per the same per-treatment flag
- Store only the **verification result and a provider reference ID**, not raw document images/video, in your own database — let the verification provider hold the sensitive biometric/document data under their own compliance regime, and you hold a pointer plus the pass/fail outcome. This significantly reduces your own data protection burden and is a strong, specific thing to mention in a proposal ("I don't store raw ID documents/biometrics myself — I integrate a specialist provider and store only the verification outcome")

---

## 5. Security, GDPR & Audit — Design Principles

This section is what a regulated-healthcare client is actually screening for in a proposal, more than any specific feature:

- **Role-based access control**, enforced server-side, for prescriber/dispenser/manager/developer roles exactly as specified — and enforced via Postgres RLS as a DB-layer backstop, not application logic alone (consistent with the multi-tenant pattern used across your other portfolio work, worth mentioning explicitly)
- **Comprehensive audit logging** (Section 2's `audit_log` table) — every access to patient clinical data, every prescription decision, every dosage change logged with actor, timestamp, and before/after state. This is not optional infrastructure for this domain; it's often a specific regulatory expectation (e.g. under GPhC/CQC-adjacent governance in the UK context) and the first thing an auditor or a legal dispute would ask for
- **Encryption at rest** for PII/clinical fields, and **encryption in transit** (TLS everywhere, including the internal API between the two systems — don't assume "internal" means "safe to leave unencrypted")
- **GDPR right-to-erasure vs. medical record retention conflict** — worth flagging explicitly rather than glossing over: UK medical record retention requirements typically **override** a patient's GDPR erasure request for clinical records, for a defined retention period. The correct implementation is a "soft anonymization" pathway (strip directly identifying fields, retain the clinical record for the legally required period) rather than either hard-deleting everything or refusing all erasure requests — this exact tension is something the client's compliance team will have a specific policy on, and the system should be built to support whatever that policy turns out to be, not assume one
- **Data minimization on the dispensing side** — the Dispensing System likely doesn't need full consultation answers, only what's needed to fulfill and ship (this is itself an argument for the two-system split: the API only passes across what dispensing actually needs, naturally limiting exposure)
- **Session/access logging separate from business audit logging** — who logged in, from where, accessing what record — supports both security monitoring and compliance reporting

---

## 6. Tech Stack (a reasonable, defensible choice — adapt per your actual expertise)

| layer | choice | notes |
|---|---|---|
| Patient/Prescribing backend | Node.js/TypeScript or Java/Spring Boot | either is defensible; Spring Boot's maturity in regulated-industry contexts (banking, healthcare) is a point worth making if that's your background |
| Dispensing backend | Same or different stack — this is exactly where the two-system split gives you freedom | could reasonably be a simpler stack given its narrower scope |
| DB | PostgreSQL (both systems, separate instances/schemas) | RLS support, strong audit/consistency story |
| Frontend | React or Next.js (SEO requirement pushes toward Next.js for the public storefront specifically) | mobile-first, per the brief |
| Internal API between systems | REST, versioned, OpenAPI-documented | gRPC is defensible too if both sides are internal-only and performance-sensitive, but REST's operational simplicity and easier third-party auditability is a reasonable default to propose for a compliance-heavy client |
| Identity verification | Third-party (Onfido/Yoti/similar) | never build this in-house |
| Payments/subscriptions | Stripe (subscriptions + one-off), UK-compliant | strong existing support for the recurring-billing-triggers-new-issue pattern |
| Hosting | AWS or Azure, UK/EU region specifically | data residency is likely a real requirement for UK healthcare data, confirm explicitly rather than assuming |
| IaC | Terraform | given "we own our infrastructure outright" is a non-negotiable term, repeatable, client-owned infra-as-code is exactly the right answer to that requirement |

---

## 7. Suggested Answers to Their Application Questions

Since they've asked five specific things, here's how to think through each:

**1. Relevant past work:** Lead with whichever of your portfolio projects has the closest *shape* to this — TaxFlow India (regulated, sensitive personal data, RLS-based isolation, deadline/compliance-as-data) and LedgerFlow (event-driven, correctness-critical, idempotency) are your strongest analogues even though neither is literally healthcare. Be honest that you haven't built a literal pharmacy platform if that's true — frame it as "here's regulated/high-stakes system experience across domains," which is what they're actually screening for given the explicit healthcare-or-fintech-or-regulated wording.

**2. Build + retainer structure:** Given they explicitly want a long-term partner, propose a structure like: fixed-price (or milestone-based) for the initial MVP build, transitioning to a **monthly retainer for ongoing development + maintenance** post-launch — clients in this exact situation are usually relieved to see you've thought about the *after*, not just the build.

**3. Rate and estimating approach:** Be honest about your rate (see the earlier rate-setting guidance in this conversation), and for estimating, propose a **paid discovery/scoping phase** before committing to a fixed MVP price — entirely reasonable and expected for a project this complex, and it directly matches their own stated process ("full compliance detail comes later... under NDA"), so proposing a paid scoping phase mirrors their own structure back at them, which reads as sophisticated rather than presumptuous.

**4. IP transfer confirmation:** Straightforward yes if true — state it plainly and briefly; over-explaining this one can read as uncertain.

**5. Solo or team:** Answer honestly. If solo, be upfront that you'd bring in a designer as a subcontractor if needed for the storefront/UI polish (which they explicitly allow — "small teams welcome") rather than claiming a team you don't have.

---

## 8. Originality Note

This is a generalized reference architecture for the category of "online prescribing pharmacy" platforms, built around publicly-known regulatory concepts (GDPR, UK healthcare data handling patterns) and standard software architecture principles — not a reproduction of any specific company's confidential specification, which this brief explicitly withholds pending NDA. Treat this as your own study material and a basis for a real proposal, not as content to present as an existing built product, since (per Section 7) honesty about what you have and haven't built before is exactly what a client in a regulated industry will value most.
