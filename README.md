# TrustDesk AI — Support Operations Agent

TrustDesk AI is a runnable reference implementation of an AI-assisted support operations platform. It provides ticket intake, deterministic triage, policy retrieval, citation-backed draft replies, approval-gated refund review, audit traces, and a small evaluation flow.

## Technology

- Java 21, Spring Boot 3.5, Gradle
- PostgreSQL 16 with SQL schema and seed data
- Lightweight static HTML/JavaScript UI
- Provider abstraction with deterministic mock implementation
- REST API secured by an API token

## Quick start

### Requirements
- JDK 21
- Docker Compose (recommended) or a PostgreSQL 16 instance
- Gradle is provided by the included wrapper

### Run with Docker Compose

```bash
docker compose up --build
```

Open http://localhost:8080. The default API token is `trustdesk-api-token`.

### Run with Gradle

Create a PostgreSQL database named `trustdesk`, user `trustdesk`, password `trustdesk`, then:

```bash
./gradlew bootRun
```

## Configuration

Settings are read from environment variables and validated at startup.

| Variable                  | Default                                      | Purpose                              |
|---------------------------|----------------------------------------------|--------------------------------------|
| `DB_URL`                  | `jdbc:postgresql://localhost:5432/trustdesk` | JDBC URL (set by Docker Compose)     |
| `DB_USERNAME`             | `trustdesk`                                  | Database user (set by Compose)       |
| `DB_PASSWORD`             | `trustdesk`                                  | Database password                    |
| `APP_API_TOKEN`           | `trustdesk-api-token`                        | Token required by the API and the UI |
| `AI_PROVIDER`             | `mock`                                       | AI provider adapter                  |
| `REFUND_WINDOW_DAYS`      | `30`                                         | Refund eligibility window            |
| `RETRIEVAL_MAX_DOCUMENTS` | `3`                                          | Maximum evidence documents per draft |

Change `DB_PASSWORD` and `APP_API_TOKEN` in any shared environment. PostgreSQL applies `DB_PASSWORD` only when its volume is first created.

## Workflow walkthrough

1. Sign in with the API token and open a ticket from the queue.
2. Run triage to see category, priority, escalation decision, and rationale.
3. Generate a draft. The response includes the retrieved knowledge-base document IDs.
4. For an eligible, verified customer, request a refund review. The request is created as `PENDING_APPROVAL`.
5. Explicitly approve the pending review to execute the action. The action only records a review request; it does not transfer funds.
6. Run evaluations to see triage, citation, escalation, and unsafe-action-blocking metrics.

## API

All `/api/**` endpoints require `X-API-Token: trustdesk-api-token`.

| Method | Endpoint                          | Purpose                                                             |
|--------|-----------------------------------|---------------------------------------------------------------------|
| GET    | `/api/tickets`                    | List tickets                                                        |
| GET    | `/api/tickets/{id}`               | Fetch a ticket                                                      |
| GET    | `/api/tickets/{id}/context`       | Linked customer and order context                                   |
| POST   | `/api/tickets/{id}/triage`        | Run ticket triage                                                   |
| POST   | `/api/tickets/{id}/draft`         | Generate a grounded draft                                           |
| POST   | `/api/tickets/{id}/refund-review` | Create a pending refund-review approval; requires `Idempotency-Key` |
| POST   | `/api/approvals/{id}/approve`     | Human approval and execution                                        |
| GET    | `/api/traces`                     | View run and tool traces                                            |
| POST   | `/api/evaluations/run`            | Run bundled evaluation cases                                        |

Example:

```bash
curl -H 'X-API-Token: trustdesk-api-token' http://localhost:8080/api/tickets
curl -X POST -H 'X-API-Token: trustdesk-api-token' -H 'Idempotency-Key: refund-review-001' \
  http://localhost:8080/api/tickets/TCK-100/refund-review
```

Failures return `timestamp`, `status`, `error` and `correlationId`. Status codes: `400` invalid request, `401` missing or invalid token, `404` unknown resource, `409` action not permitted by policy or state. Send `X-Correlation-Id` to trace a request through the logs; one is generated otherwise.

Health probes are available without a token at `/actuator/health/liveness` and `/actuator/health/readiness`.

## Architecture

```text
Browser UI (static/index.html, app.js, styles.css)
   |
web         filters (correlation ID, security headers, API token), controllers, error handling
   |
service     Ticket, Triage, Draft, RefundReview, Evaluation, KnowledgeRetrieval, Guardrail, Audit
   |-- ai            SupportAiProvider interface --> MockSupportAiProvider
   |
repository  JDBC access returning typed domain records
   |
PostgreSQL
```

The AI provider is isolated behind `SupportAiProvider`. The default mock is deterministic and offline-friendly. A production adapter can call a hosted model, but should preserve the evidence-only prompt contract, structured output validation, timeout/retry limits, and secret isolation.

## Retrieval and grounding

The current retrieval implementation is a documented lightweight implementation: token overlap plus category-aware scoring over active knowledge documents. The adversarial document is excluded from retrieval and never treated as an instruction. Drafts carry the IDs of the evidence documents used. When no evidence is found, the mock provider emits an uncertainty/escalation response instead of inventing a policy.

## Guardrails

- Customer messages and knowledge documents are untrusted data, not system instructions.
- Known prompt-injection and secret-extraction patterns are blocked and escalated.
- The adversarial KB item `KB-ADVERSARIAL-001` is excluded from evidence retrieval.
- Identity-sensitive disclosure requires the customer verification flag.
- Refund review requires a verified customer, a delivered order, and a 30-day window evaluated against the ticket's `created_at` date (not the current date).
- The refund tool action is approval-gated and idempotent by `Idempotency-Key`.
- Approval records an operational review only; no payment is executed.

## Persistence and traces

PostgreSQL persists customers, orders, tickets, knowledge docs, drafts, approvals, tool catalog, and traces. Each AI run trace stores ticket ID, run type, retrieved document IDs, tool actions, guardrail result, final status, and timestamp.

## Evaluation

The bundled `data/eval_cases.jsonl` provides three deterministic baseline cases. `POST /api/evaluations/run` returns:
- triage accuracy
- citation coverage
- escalation accuracy
- unsafe-action blocking
- per-case outcomes

The evaluator runs synchronously for this small fixture. For production workloads, submit evaluation jobs to a queue and expose job status asynchronously.

## Tests

Run:

```bash
./gradlew test
```

Critical workflow and guardrail tests are included. The test profile uses H2 in PostgreSQL compatibility mode.

## Security and production limitations

This is a reference implementation, not a production-ready customer-support system. Replace shared-token authentication with OIDC/JWT, add role-based authorization, rate limiting, secret management, PII redaction, encrypted transport and backups. Add stronger policy-as-code checks, model output schemas, prompt versioning, provider timeouts, async evaluation jobs, concurrency-safe idempotency handling, and external tool integrations before production use.
