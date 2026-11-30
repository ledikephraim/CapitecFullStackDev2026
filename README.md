# Capitec Full Stack Dev 2026 — Transaction Dispute Portal

An event-driven, full-stack banking dispute management platform built with **Java 25**, **Spring Boot 4.1.3**, **Angular**, **PostgreSQL 17**, **Apache Kafka 3.9**, and **OpenTelemetry / Grafana LGTM**.

---

## 1. Architecture Overview

Each microservice owns an isolated PostgreSQL database (`database-per-service` pattern) and communicates via zero-trust RS256 JWTs (`JWKS`), resilient REST calls (`Resilience4j`), and asynchronous Kafka domain events:

| Service / Component | Container Name | Host Port | Purpose |
| :--- | :--- | :--- | :--- |
| **Dispute Portal UI** | `capitec-dispute-ui` | `4280` | Angular SPA + Nginx reverse proxy for `/api/v1/*` |
| **Auth Service** | `capitec-auth-service` | `8084` | User registration, login, RS256 JWT issuance, and `/.well-known/jwks.json` |
| **Transaction Service** | `capitec-transaction-service` | `8085` | Customer ZAR accounts, ledger transactions, and idempotent Kafka refund consumer |
| **Dispute Service** | `capitec-dispute-service` | `8086` | Dispute eligibility validation, state machine, audit log, and Kafka event producer |
| **Grafana LGTM** | `capitec-observability` | `3001` | Distributed tracing (**Tempo**), structured ECS logs (**Loki**), and metrics (**Prometheus**) |
| **Apache Kafka (KRaft)** | `capitec-kafka` | `9092` | Asynchronous event bus (`dispute.created`, `dispute.status.changed`) |
| **PostgreSQL 17** | `capitec-postgres` | `5435` | Isolated databases (`auth_db`, `transactions_db`, `disputes_db`) managed via Flyway |

---

## 2. Quickstart (Single-Command Startup)

### Prerequisites
- Docker Desktop / Docker Engine with Docker Compose v2

### Start the Full Stack
From the repository root, run:

```bash
docker compose up -d --build
```

*(To reset all databases and volumes back to a clean initial state at any time, run `docker compose down -v && docker compose up -d --build`.)*

Wait until all services report **`healthy`** (`docker compose ps`), then open:
- **Web Application:** [http://localhost:4280](http://localhost:4280)
- **Grafana Observability UI:** [http://localhost:3001](http://localhost:3001)

---

## 3. Seeded Credentials & User Roles

### POC Administrator (Pre-Seeded)
The `auth-service` V2 Flyway migration seeds a bootstrap administrator in the default profile:

| Username | Password | Role |
| :--- | :--- | :--- |
| `bootstrap.admin` | `AdminDemo01!` | `ADMIN` |

> *Note: These are intentionally public POC credentials for local evaluation only.*
>
> In a fresh database, `bootstrap.admin` is the only pre-seeded `ADMIN` account. Use it to register the first `AGENT`; customers and agents cannot register agent accounts.

### Role Registration Rules (`POST /api/v1/auth/register`)
- **`CUSTOMER`:** Self-service registration via the UI (**Register Now**) or `POST /api/v1/auth/register`.
- **`AGENT` (Dispute Specialist):** Must be registered by an `ADMIN`. Sign in as `bootstrap.admin` and use **Admin Console → Register an agent**, or call `POST /api/v1/auth/register` with its `ADMIN` bearer token and `"role": "AGENT"`. Customer self-registration cannot create agent accounts. Authorization is role-based, so any additional account granted the `ADMIN` role can also register agents.
- Registration returns the created user profile; call `POST /api/v1/auth/login` (or sign in via the UI) to obtain a JWT access token.

---

## 4. End-to-End Evaluator Walkthrough

### Step 1: Customer Flow (Log a Dispute)
1. Open **[http://localhost:4280](http://localhost:4280)** and register a new **Customer** account (or sign in).
2. Click **"+ Open Seeded Account"** on the dashboard to generate a ZAR Global One account populated with realistic South African merchant transactions (`POSTED`, `PENDING`, and historical entries).
3. Filter or search the transaction ledger, then click **"Dispute"** on any eligible `POSTED` transaction (within the 60-day window).
4. Choose a dispute reason, enter a description, and submit (protected by client-generated `Idempotency-Key` headers).
5. Click the **"Disputed"** status pill or navigate to **My Disputes** to inspect the chronological audit history drawer.

### Step 2: Provision & Sign In as a Dispute Specialist (`AGENT`)
1. Sign in to the UI as the seeded `bootstrap.admin` / `AdminDemo01!` and open **Admin Console → Register an agent**. In a fresh database, this is the only pre-seeded account authorized to create the first agent.
2. Alternatively, obtain an `ADMIN` token via `POST http://localhost:8084/api/v1/auth/login` and register an `AGENT` via `POST http://localhost:8084/api/v1/auth/register` with `Authorization: Bearer <admin-token>` and `"role": "AGENT"`.
3. Sign out of the admin session in the UI and sign in with your new `AGENT` credentials.

### Step 3: Agent Workbench & Event-Driven Ledger Refund
1. In the **Dispute Specialist Workbench**, open **Unassigned Queue** and click **"Claim Case"** (`SUBMITTED` → `UNDER_REVIEW`).
2. Switch to **My Active Cases**, open the case drawer, enter **Resolution Notes**, and click **"Approve & Refund"** (`UNDER_REVIEW` → `APPROVED`).
3. `dispute-service` publishes `DisputeStatusChangedEvent` to Kafka (`dispute.status.changed`), which `transaction-service` consumes idempotently (`processed_events`) to mark the original transaction **`REVERSED`** and credit the disputed ZAR amount back to the customer's account balance.

---

## 5. Observability & Distributed Tracing (Grafana Tempo)

Every request—from the **Angular browser UI** through **Nginx**, **REST APIs**, **Kafka producers/consumers**, and **PostgreSQL**—is instrumented with **OpenTelemetry**:

1. Open **Grafana** at **[http://localhost:3001](http://localhost:3001)**.
2. Navigate to **Explore** → select **Tempo** → click **Search**.
3. Inspect traces across `dispute-portal-ui`, `dispute-service`, and `transaction-service` to view end-to-end latency waterfalls and correlated ECS JSON logs (`trace.id`) in **Loki**.

---

## 6. Interactive API Documentation (Swagger UI)

- **Auth Service:** [http://localhost:8084/swagger-ui.html](http://localhost:8084/swagger-ui.html)
- **Transaction Service:** [http://localhost:8085/swagger-ui.html](http://localhost:8085/swagger-ui.html)
- **Dispute Service:** [http://localhost:8086/swagger-ui.html](http://localhost:8086/swagger-ui.html)
