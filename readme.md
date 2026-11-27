# Mortgage Pricing Exception Service

A small internal service for managing mortgage pricing exception requests.

A relationship manager requests an interest rate discount. An authorized reviewer approves or declines the request.

The service maintains revision history, prevents duplicate submissions and makes approved discounts available to the mortgage process.

## Features

- Create and submit pricing exception requests.
- Approve or decline requests with reviewer information and timestamps.
- Revise declined requests without losing previous decisions.
- Prevent stale approvals and duplicate request creation.
- Retrieve approved discounts for mortgage applications.
- Role-based authentication and authorization.
- A lightweight browser-based user interface.
- Optional AI assistance for reviewing business justifications.

## Technology Stack

| Component | Technology |
|---|---|
| Backend | Java, Spring Boot |
| REST API | Spring MVC |
| Database | PostgreSQL 17 |
| Persistence | Spring Data JPA, Hibernate |
| Database migrations | Liquibase |
| Authentication | Keycloak 26.4.0, OpenID Connect |
| Authorization | OAuth 2.0, Spring Security, JWT |
| Frontend | HTML, CSS, JavaScript |
| Infrastructure | Docker Compose |
| Build management | Maven |
| Testing | JUnit, Mockito, Postman |
| Optional AI | Ollama, Qwen2.5 3B |

Development and testing were performed using Java 21.

## Why OAuth 2.0 and OpenID Connect?

I chose OAuth 2.0 and OpenID Connect with Keycloak to separate identity management from business logic. This avoids implementing password management and token issuance within the application.

OpenID Connect provides