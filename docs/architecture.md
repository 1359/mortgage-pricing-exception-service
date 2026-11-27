# System Architecture

## 1. Overview

The Mortgage Pricing Exception Service is an internal application that enables relationship managers to request mortgage interest rate discounts and authorized reviewers to approve or decline those requests.

The application follows a layered architecture with a REST API, persistent storage, role-based authorization, a lightweight web interface and an optional AI assessment capability.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Backend | Java, Spring Boot |
| REST API | Spring MVC |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Database migrations | Liquibase |
| Authentication | Keycloak, OpenID Connect |
| Authorization | Spring Security, JWT |
| Frontend | HTML, CSS, JavaScript |
| Local infrastructure | Docker |
| Build management | Maven Wrapper |
| Automated testing | JUnit, Mockito |
| API testing | Postman |
| Optional AI | Ollama, Qwen2.5 3B |

## 3. Architecture Diagram

```mermaid
flowchart TD
    Manager[Relationship Manager] --> UI[Web Interface]
    Reviewer[Authorized Reviewer] --> UI
    UI --> KC[Keycloak]
    UI --> API[Spring Boot REST API]
    Postman[Postman] --> API
    API --> Security[Spring Security]
    Security --> Controller[REST Controllers]
    Controller --> Service[Business Services]
    Service --> Domain[Domain Entities]
    Service --> Repository[JPA Repositories]
    Repository --> DB[(PostgreSQL)]
    Liquibase --> DB
    Controller --> AI[Pricing Assessment Service]
    Policy[Pricing Policy Document] --> AI
    AI --> Ollama[Local Ollama Model]
```

## 4. Application Layers

### Presentation Layer

The web interface allows managers to create, submit and revise pricing exception requests. Reviewers can inspect requests, review revision history and approve or decline pending requests.

The frontend uses standard HTML, CSS and JavaScript without an additional frontend framework.

### API Layer

REST controllers expose HTTP endpoints for mortgage applications, pricing exception requests, revision history, approved discounts and optional AI assessments.

### Business Layer

Business services enforce:

- Request ownership.
- Valid state transitions.
- Discount and justification validation.
- Revision consistency.
- Idempotent request creation.
- Separation between request creation and approval.
- Prevention of multiple approved exceptions for the same mortgage application.

### Persistence Layer

Spring Data JPA repositories provide database access. PostgreSQL stores mortgage applications, pricing exception requests and their revisions.

Liquibase manages database schema changes and demonstration data.

## 5. Request Lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT: Create
    DRAFT --> PENDING: Submit
    PENDING --> APPROVED: Approve
    PENDING --> DECLINED: Decline
    DECLINED --> DRAFT: Create new revision
    APPROVED --> [*]
```

Submitted requests cannot be edited directly. A declined request can be revised and resubmitted.

Each revision preserves its requested discount, business justification and recorded review decision.

Approval and decline operations require the expected revision number to prevent decisions against stale request versions.

## 6. Data Model

```mermaid
erDiagram
    MORTGAGE_APPLICATION ||--o{ PRICING_EXCEPTION_REQUEST : contains
    PRICING_EXCEPTION_REQUEST ||--|{ PRICING_EXCEPTION_REVISION : maintains
```

- **Mortgage Application:** Represents an existing mortgage application.
- **Pricing Exception Request:** Represents the overall request, its owner, current status and current revision.
- **Pricing Exception Revision:** Preserves the discount, justification, creation metadata and review decision for an individual revision.

Mortgage applications are seeded through Liquibase because mortgage origination is outside the scope of this service.

## 7. Security Architecture

Keycloak provides authentication and role information through JWT access tokens.

The browser uses the Authorization Code Flow with PKCE.

Spring Security validates access tokens and enforces endpoint-level authorization.

The application supports two roles:

- MANAGER: Create, submit and revise owned requests.
- REVIEWER: Approve or decline eligible pending requests.

Both roles can inspect requests and revision history in this demonstration.

Business-level authorization is enforced independently of frontend controls.

## 8. Transaction and Concurrency Management

The application uses:

- Transactional business operations.
- Pessimistic database locking for request state changes.
- PostgreSQL transaction-level advisory locks for idempotent creation.
- Expected revision validation for review operations.
- A partial unique database index to prevent multiple approved exceptions for one mortgage application.

These mechanisms protect business invariants at both application and database levels.

## 9. Optional AI Assessment

The AI assessment component uses a locally hosted language model through Ollama.

Deterministic numerical policy checks are performed by Java. The language model assists with qualitative analysis of business justifications, missing information and questions for reviewers.

AI assessments are advisory only. They do not modify request status, approve requests or persist assessment results.

The AI feature is disabled by default and is not required for the core workflow.

## 10. Architectural Scope and Limitations

The application is designed as a locally runnable demonstration rather than a production banking platform.

Production deployment would require additional controls, including HTTPS, secure secret management, stricter data access policies, token audience validation, operational monitoring, comprehensive integration testing and formal governance of AI usage.