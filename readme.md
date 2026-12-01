# Mortgage Pricing Exception Service

## Project Overview

This project implements an internal service for managing mortgage interest rate discount requests.

The goal is to provide a controlled and traceable approval process instead of allowing mortgage discounts to be applied directly without review.

A relationship manager can request a discount for an existing mortgage application. An authorized reviewer can approve or decline the request. If declined, the manager can revise and resubmit it without losing the previous revision or decision.

The approved discount can then be retrieved by the mortgage process through a REST API.

The application includes a browser-based user interface, role-based access control, revision history, duplicate request prevention and optional AI-assisted assessment.

## Quick Start

### 1. Prerequisites

- Java 21
- Docker Desktop with Docker Compose
- Git
- A web browser

Maven does not need to be installed separately because the Maven Wrapper is included.

Ollama and Postman are optional.

### 2. Clone the repository

```bash
git clone https://github.com/1359/mortgage-pricing-exception-service.git
cd mortgage-pricing-exception-service
```

### 3. Start PostgreSQL and Keycloak

Make sure Docker Desktop is running.

From the project root, execute:

```bash
docker compose up -d
```

Check the containers:

```bash
docker compose ps
```

Wait until Keycloak has completed its startup and imported the pricing realm.

To inspect the Keycloak logs:

```bash
docker compose logs -f keycloak
```

Press Ctrl+C to exit the log view.

PostgreSQL and Keycloak are configured automatically through Docker Compose. The Keycloak realm, client, roles and demo users are included in the repository.

### 4. Start the Spring Boot application

On Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux or macOS:

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

Liquibase automatically creates the database schema and inserts demo data.

The AI feature is disabled by default, so no external AI service is required.

### 5. Open the application

Open the following URL in your browser:

http://localhost:8081/index.html

### Demo Accounts

| Role | Username | Password |
|---|---|---|
| Manager | manager | Manager123! |
| Reviewer | reviewer | Reviewer123! |

These credentials are intended only for the local demo environment.

### Local Services

| Service | Address |
|---|---|
| Application | http://localhost:8081/index.html |
| Keycloak | http://localhost:8180 |
| PostgreSQL | localhost:5433 |

## How to Explore the Application

The following scenario demonstrates the main business workflow.

### Step 1: Create a request

Log in as the Manager.

- Select mortgage application APP-1003.
- Enter a requested discount of 35 basis points.
- Enter a business justification.
- Create the request.

The request is created in DRAFT status with revision 1.

### Step 2: Submit the request

Select the newly created request and submit it for review.

The status changes to PENDING.

### Step 3: Decline the request

Log out and log in as the Reviewer.

Open the pending request and decline it.

The status changes to DECLINED. The reviewer identity and decision timestamp are recorded.

### Step 4: Revise the request

Log out and log in as the Manager.

Open the declined request and revise the discount to 25 basis points with an updated justification.

The request returns to DRAFT status with revision 2.

Submit it again for review.

### Step 5: Approve the request

Log out and log in as the Reviewer.

Open the request and approve revision 2.

The status changes to APPROVED.

### Step 6: Review the result

Inspect the revision history.

The original declined revision and the approved revision remain available.

The approved discount is now 25 basis points and can be retrieved through the mortgage application API.

Note: APP-1003 is recommended for this scenario on a fresh database. APP-1001 and APP-1002 already have seeded example requests.

## Business Rules

- Only an authorized Manager can create pricing exception requests.
- A Manager can submit and revise their own requests.
- Only an authorized Reviewer can approve or decline a pending request.
- A Reviewer cannot review their own request.
- Submitted requests cannot be edited while awaiting review.
- A declined request can be revised and resubmitted.
- Previous revisions and decisions are preserved.
- Approval and decline operations must reference the expected revision.
- Stale review attempts are rejected.
- Request creation supports idempotency to prevent duplicate requests caused by retries.
- Only one approved pricing exception is allowed per mortgage application.
- Requested discounts must be between 1 and 100 basis points.
- A business justification is required.

## REST API

All business endpoints require a valid access token.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /mortgage-applications | List mortgage applications |
| GET | /pricing-exceptions | List pricing exception requests |
| POST | /pricing-exceptions | Create a request |
| GET | /pricing-exceptions/{id} | Retrieve a request |
| POST | /pricing-exceptions/{id}/submit | Submit a request |
| POST | /pricing-exceptions/{id}/revise | Revise a declined request |
| POST | /pricing-exceptions/{id}/approve | Approve a request |
| POST | /pricing-exceptions/{id}/decline | Decline a request |
| GET | /pricing-exceptions/{id}/revisions | Retrieve revision history |
| GET | /mortgage-applications/{id}/approved-discount | Retrieve the approved discount |
| POST | /pricing-assessments | Request an optional AI assessment |

Request creation requires an Idempotency-Key header.

Approval and decline require the expectedRevision query parameter.

## Postman Collection

A Postman collection is included in:

`postman/Mortgage-Pricing-API.postman_collection.json`

Import the collection into Postman.

Obtain separate OAuth 2.0 access tokens for the Manager and Reviewer folders using the provided demo accounts.

The collection includes requests and assertions for the main workflow, idempotency, stale revision handling and optional AI assessment.

The collection was reconstructed and successfully imported into Postman. Its full workflow was not rerun after reconstruction.

## Running Automated Tests

On Windows:

```powershell
.\mvnw.cmd clean test
```

On Linux or macOS:

```bash
./mvnw clean test
```

The final automated test run completed successfully:

- Tests run: 20
- Failures: 0
- Errors: 0
- Skipped: 0

Manual testing also covered the main approval workflow, authorization, duplicate request creation, concurrent retries and stale revision handling.

Further details are available in [Testing Documentation](docs/testing.md).

## Technology Stack

| Component | Technology |
|---|---|
| Backend | Java, Spring Boot |
| REST API | Spring MVC |
| Database | PostgreSQL 17 |
| Persistence | Spring Data JPA, Hibernate |
| Database migrations | Liquibase |
| Identity management | Keycloak 26.4.0 |
| Authentication | OpenID Connect |
| Authorization | OAuth 2.0, Spring Security, JWT |
| Frontend | HTML, CSS, JavaScript |
| Infrastructure | Docker Compose |
| Build management | Maven |
| Testing | JUnit, Mockito, Postman |
| Optional AI | Ollama, Qwen2.5 3B |

Development and testing were performed using Java 21 on Windows.

## Architecture and Design Decisions

I chose a layered monolithic architecture to keep the application simple to develop, test and run locally.

Controllers handle HTTP requests, services implement business rules and transaction boundaries, and repositories handle database access.

PostgreSQL provides persistent storage and database-level integrity constraints.

Pessimistic locking protects concurrent workflow updates. Idempotency keys and transaction-level advisory locks protect request creation against duplicate retries.

I chose OAuth 2.0 and OpenID Connect with Keycloak to separate identity management from business logic instead of implementing password management and token issuance within the application.

Further documentation:

- [Architecture](docs/architecture.md)
- [Design Decisions](docs/design-decisions.md)
- [Testing](docs/testing.md)
- [AI Assessment](docs/ai-assessment.md)

## Optional AI-Assisted Assessment

The application includes an optional AI feature that helps Managers and Reviewers assess the quality of a discount justification against a fictional pricing policy.

The feature identifies potentially missing information and suggests questions for further review.

Deterministic numerical checks are performed in Java. The language model assists with qualitative analysis.

The AI does not approve or decline requests, modify workflow state or replace human judgment.

### Enable AI

Install and start Ollama:

https://ollama.com/

Download the model:

```bash
ollama pull qwen2.5:3b
```

Start the application with AI enabled.

On Windows (PowerShell):

```powershell
$env:AI_ENABLED="true"
.\mvnw.cmd spring-boot:run
```

On Linux or macOS:

```bash
AI_ENABLED=true ./mvnw spring-boot:run
```

The default Ollama endpoint is:

http://localhost:11434

The default model is `qwen2.5:3b`.

The main pricing exception workflow remains available when AI is disabled or unavailable.

## AI-Assisted Development

I used AI tools during development to support implementation, debugging, test design, documentation and code review.

I reviewed the suggestions, tested the implemented behavior and rejected suggestions that did not match the business requirements.

The optional AI assessment feature was also evaluated manually. Inconsistent numerical reasoning from the language model led me to move deterministic policy checks into Java.

## Assumptions and Limitations

- Mortgage applications are represented by seeded demo data.
- The pricing policy is fictional and intended for demonstration.
- Both business roles can read pricing exception requests.
- Authentication and infrastructure settings are intended for local development.
- The application is not intended to be deployed directly to production.
- AI output is advisory and may contain inaccuracies.

For production use, I would introduce stronger identity and access controls, secure secret management, HTTPS, monitoring, audit logging, automated deployment pipelines and additional integration and concurrency tests.

## Troubleshooting

If the application fails to start:

- Verify that Java 21 is available using `java -version`.
- Verify that Docker Desktop is running.
- Check the containers using `docker compose ps`.
- Check PostgreSQL and Keycloak logs using `docker compose logs`.
- Make sure ports 8081, 8180 and 5433 are available.
- Wait for Keycloak to complete its startup before starting Spring Boot.

## Stop the Application

Stop Spring Boot with Ctrl+C.

Stop the infrastructure:

```bash
docker compose down
```

To reset the local environment completely:

```bash
docker compose down -v
```

Warning: The reset command deletes the local database and Keycloak volumes, including existing demo changes.

## Time Spent

Approximately 15 hours, spread across several evenings alongside my full-time job.