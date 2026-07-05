# RxBridge

RxBridge is a reference implementation of an online private prescribing platform: patient consultation, prescriber review, clinically-adjustable subscriptions, and a decoupled dispensing backend. It's built as an original design pattern for this category of regulated healthcare platform — patient-facing storefront and consultation engine on one side, label/invoicing/courier/inventory on the other, talking to each other over a versioned internal API rather than sharing a database.

Full architectural rationale lives in [`docs/rxbridge-architecture-doc.md`](docs/rxbridge-architecture-doc.md). This README covers what's actually built and how to run it.

## Architecture

```
┌─────────────────────────────────┐         ┌──────────────────────────────┐
│   PATIENT / PRESCRIBING SYSTEM   │         │      DISPENSING SYSTEM        │
│         (apps/patient-system)     │         │      (apps/dispensing-system) │
│                                    │         │                                │
│  - Patient storefront (Next.js)   │         │  - Label generation            │
│  - Consultation engine (rules     │  REST   │  - Invoicing                   │
│    engine, data-driven branching) │────────▶│  - Courier integration (mock)  │
│  - Prescriber review/approval      │  API    │  - Inventory management        │
│  - Subscription management         │◀────────│  - Dispatch tracking            │
│  - Patient/prescriber messaging     │         │                                │
└─────────────────────────────────┘         └──────────────────────────────┘
              │                                              │
              ▼                                              ▼
      Patient/Clinical DB                          Dispensing/Logistics DB
      (Postgres, RLS-enforced)                     (Postgres, RLS-enforced)
```

The two systems are genuinely decoupled: separate Spring Boot applications, separate Postgres databases, no shared tables or foreign keys across the boundary — only a versioned, internal-API-key-authenticated REST contract, and only the fields dispensing actually needs to fulfil an order (never full consultation answers).

## Tech stack

| Layer | Choice |
|---|---|
| Patient/Prescribing backend | Java 21, Spring Boot 3, Spring Security, Spring Data JPA |
| Dispensing backend | Java 21, Spring Boot 3 (same stack, independently deployable) |
| Database | PostgreSQL 16, one instance per service, Flyway migrations, Postgres Row-Level Security |
| Frontend | Next.js 16 (App Router), TypeScript, Tailwind CSS |
| Payments | Stripe (Checkout Sessions, subscriptions, webhooks) — with an auto-activating mock mode when no real key is configured |
| Auth | JWT (HS256), BCrypt password hashing |
| Docs | springdoc-openapi / Swagger UI on both backends |
| Orchestration | Docker Compose |

## Repo layout

```
rx-bridge/
├── docs/                       architecture reference doc
├── infra/                      Postgres init scripts (RLS-safe runtime roles)
├── docker-compose.yml
├── .env.example
└── apps/
    ├── patient-system/         Spring Boot — consultations, prescriptions, subscriptions, billing
    ├── dispensing-system/      Spring Boot — labels, dispatch, inventory
    └── web/                    Next.js — storefront, patient portal, prescriber dashboard, staff tools
```

## What's implemented

**Consultation → prescribing checkpoint** — patients browse treatments publicly (SSR, SEO-friendly), then must complete a questionnaire before checkout is possible, enforced server-side. Branching logic (`show_question` / `restrict_treatment` / `stop_journey`) is stored as data in `questionnaire_logic_rules` and evaluated by a generic rules engine — no per-treatment code branches. Consultation notes are auto-drafted from answers via templating, then editable by the reviewing prescriber.

**Prescriber review** — a queue of `pending_review` prescriptions; approving one calls the internal API to notify the dispensing system; rejecting one sends the patient an in-platform message with the reason.

**Clinically-adjustable subscriptions** — `current_dosage_instructions` is never edited directly, only through `subscription_adjustment_requests` (patient-initiated, prescriber-reviewed). Each billing cycle generates a *new* `prescriptions` row referencing the dosage in force at that moment — a mid-cycle adjustment never rewrites a past cycle's record.

**Internal staff tool** — a staff-restricted endpoint/page for creating a consultation→prescription→order chain for patients handled outside the normal flow (phone consultations), writing through the exact same tables and audit log (`created_via='internal_tool'`), not a parallel path.

**Identity verification & GDPR** — a swappable `IdentityVerificationProvider` interface (mocked; store only the outcome + a provider reference ID, never raw documents). A soft-anonymization endpoint strips PII while retaining the clinical record, for the GDPR-erasure-vs-retention conflict UK medical records raise.

**Security** — Postgres Row-Level Security on every clinical table as a DB-layer backstop behind Spring Security's own checks (the app connects as an ordinary, non-superuser Postgres role specifically so RLS can't be silently bypassed — see `infra/*/01-create-runtime-role.sh`). An explicit, append-only `audit_log` (actor, action, before/after state) and a separate `access_log` (who accessed what, regardless of mutation).

## Running it locally

Requires Docker.

```bash
cp .env.example .env
docker compose up -d --build
```

This brings up two Postgres instances, both Spring Boot services, and the Next.js frontend:

| Service | URL |
|---|---|
| Web app | http://localhost:3000 |
| Patient-system API + Swagger UI | http://localhost:8081 / http://localhost:8081/swagger-ui.html |
| Dispensing-system API + Swagger UI | http://localhost:8082 / http://localhost:8082/swagger-ui.html |

### Demo accounts (all seeded, password `password123`)

| Role | Email | System |
|---|---|---|
| Patient | `patient@rxbridge.dev` | patient-system |
| Prescriber | `prescriber@rxbridge.dev` | patient-system |
| Manager | `manager@rxbridge.dev` | patient-system |
| Developer | `developer@rxbridge.dev` | patient-system |
| Dispenser | `dispenser@rxbridge.dev` | dispensing-system only (not wired into the web UI — test via Swagger/curl at `:8082`) |

### Payments — mock mode

No Stripe account is required to exercise the full flow. If `STRIPE_SECRET_KEY` in `.env` isn't a real key, checkout auto-switches to a mock mode: payment is simulated as instantly successful (including creating a subscription), so consultation → checkout → prescriber approval → dispensing sync → subscription adjustments are all fully testable end-to-end locally.

Since mock mode never produces a real recurring Stripe invoice, the prescriber's subscription page includes a **"Simulate next billing cycle"** button that manually triggers what a real `invoice.payment_succeeded` webhook would do — generating the next cycle's prescription against the subscription's *current* (possibly since-adjusted) dosage.

To use real Stripe test-mode instead, set `STRIPE_SECRET_KEY` / `STRIPE_WEBHOOK_SECRET` / `STRIPE_PUBLISHABLE_KEY` in `.env` to real test keys from your own Stripe account and rebuild `patient-system`.

### Useful commands

```bash
docker compose ps                        # service status
docker compose logs -f patient-system     # tail logs
docker compose down                       # stop everything
docker compose down -v                    # stop AND wipe databases (fresh reseed next `up`)
```

## Testing

- `apps/patient-system`: JUnit unit tests for the rules engine (`RulesEngineServiceTest`), plus Testcontainers-based integration tests (order/subscription flows, RLS enforcement) under `src/test`.
- `apps/dispensing-system`: Testcontainers-based integration tests for the order→label→dispatch flow and RLS enforcement.
- `apps/web`: `npm run build` type-checks the whole app.

Run backend tests with `mvn test` inside either `apps/patient-system` or `apps/dispensing-system` (requires a local Docker daemon reachable by Testcontainers).

## Known limitations

This is a reference/demo build, not a production deployment:

- No real Terraform/cloud provisioning — Docker Compose only.
- Courier and identity-verification integrations are mocked (swap the `CourierProvider` / `IdentityVerificationProvider` implementations for real providers).
- No field-level encryption at rest for PII columns (would be a KMS/infra concern in a real deployment).
- Test coverage is core-path, not exhaustive.
