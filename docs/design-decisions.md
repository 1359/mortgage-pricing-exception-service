# Design Decisions

This document explains the main decisions I made during development, including the trade-offs and areas I would improve in a production implementation.

## 1. Technology Choices

I chose Java and Spring Boot because they provide a straightforward way to build a transactional REST API with authentication, validation and database access.

PostgreSQL was a good fit because the application needs reliable transactions, relational data and database-level constraints.

I kept the application as a single deployable service. Given the size of the problem, introducing microservices would have added unnecessary complexity.

## 2. Request Revisions

One of the main business questions was whether a manager should be able to change a request after submitting it.

I decided not to allow direct changes to a submitted request. Otherwise, a reviewer could approve a discount different from the one they originally reviewed.

Instead, a declined request can be revised and submitted again. Each revision has its own discount, justification and review information.

This keeps the history intact while still allowing managers to negotiate and adjust their requests.

The trade-off is that a manager cannot directly correct a pending request. A withdrawal mechanism could be added later if required by the business.

## 3. Preventing Stale Approvals

The reviewer must provide the expected revision number when approving or declining a request.

If the current revision does not match the expected revision, the API returns HTTP 409 Conflict.

This ensures that a review decision applies to the version the reviewer actually inspected.

## 4. Idempotent Request Creation

A network timeout does not necessarily mean that a request failed. The server may have completed the operation before the client lost its connection.

To handle this situation, the creation endpoint requires an Idempotency-Key header.

When the same key is used again with the same original request data, the existing request is returned rather than creating a duplicate.

If the key is reused with different request data or by a different user, the operation is rejected.

I used a PostgreSQL transaction-level advisory lock to handle concurrent creation attempts with the same key.

The database also enforces uniqueness of the idempotency key.

## 5. Concurrent Review Operations

Checking the request status alone is not sufficient when two reviewers act at nearly the same time.

I used pessimistic database locking when loading requests for state-changing operations. This allows competing operations on the same request to be processed in sequence.

The request status and revision are checked within the transaction before applying the decision.

For this application, I preferred this approach because the workflow is short and the expected level of contention is low.

## 6. One Approved Exception per Mortgage

I made the assumption that a mortgage application should have at most one approved pricing exception.

Initially, the application logic handled the retrieval of approved discounts. I later added a partial unique index in PostgreSQL to enforce this rule directly in the database.

This is important because separate pricing exception requests for the same mortgage could otherwise be approved concurrently.

A conflicting approval returns HTTP 409, and the transaction is rolled back.

## 7. Authentication and Authorization

I used Keycloak rather than implementing password management and token issuance within the application.

Spring Security handles JWT authentication and role-based endpoint access.

Managers can create, submit and revise their own requests. Reviewers can approve or decline eligible requests but cannot review their own requests.

The backend enforces these rules regardless of which client calls the API.

For simplicity, both roles can read all requests in the demonstration. In production, read access should be restricted according to organizational responsibilities and customer data access policies.

## 8. Database Migrations and Demo Data

I used Liquibase to manage database changes throughout development.

Hibernate validates the database schema rather than creating or updating it automatically.

Mortgage applications are treated as existing records from an upstream mortgage system. Creating mortgage applications is therefore outside the scope of this service.

I added a third demonstration mortgage application to test the complete workflow through the web interface without relying on an existing pricing exception request.

## 9. Frontend

I chose plain HTML, CSS and JavaScript for the user interface.

The application has a relatively small number of screens and interactions, so a separate frontend framework was not necessary.

The interface provides request creation, submission, review, revision history and optional AI assessment.

For a larger production application, I would reconsider this choice and use an established frontend framework and authentication library.

## 10. AI-Assisted Assessment

I wanted the AI feature to support the reviewer rather than make financial decisions.

During experimentation, the language model produced inconsistent results when interpreting numerical policy thresholds. This led me to move deterministic numerical checks into Java and limit the model to qualitative analysis.

The AI can identify potentially missing information and suggest questions about the manager's justification.

It cannot approve or decline requests, change discounts or update the database.

I also kept the feature optional so that the normal workflow remains available when the model is disabled or unavailable.

## 11. Production Considerations

The current implementation prioritizes a working, understandable and locally runnable solution.

Before deploying it in a real banking environment, I would focus on:

- Secure configuration and secret management.
- HTTPS and stricter token validation.
- More granular access to customer and mortgage data.
- Database integration and concurrency testing.
- Structured logging, monitoring and operational alerts.
- Audit retention and regulatory requirements.
- AI output evaluation, privacy controls and policy governance.

These areas are deliberately outside the current implementation scope.