# Testing and Validation

## 1. Testing Approach

I used a combination of automated tests, manual API testing, database queries and browser-based testing.

I focused primarily on the business rules and failure scenarios that could affect the correctness of a pricing decision.

## 2. Automated Tests

The automated test suite includes:

- PricingExceptionRequestTest
- PricingExceptionServiceTest
- PricingApplicationTests

The domain tests cover request lifecycle transitions and review metadata. The service tests cover business rules, authorization and input validation.

The application context test checks that the Spring Boot application can initialize successfully in the configured environment.

### Running the Tests

On Windows:

```powershell
.\mvnw.cmd test
```

On Linux or macOS:

```bash
./mvnw test
```

### Final Test Results

Executed on 27 November 2026.

| Metric | Result |
|---|---:|
| Tests executed | 20 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Execution time | 23.812 seconds |
| Build result | SUCCESS |

## 3. Manual API Testing

I used Postman to exercise the API with separate manager and reviewer accounts.

The following scenarios were tested during development:

| Scenario | Observed result |
|---|---|
| Create a pricing exception | Request created |
| Submit a draft | Status changed to PENDING |
| Decline a pending request | Status changed to DECLINED |
| Revise a declined request | New revision created |
| Approve a resubmitted request | Status changed to APPROVED |
| Retrieve revision history | Previous revisions and decisions returned |
| Submit an invalid discount | HTTP 400 |
| Request an unknown mortgage application | HTTP 404 |
| Manager attempts approval | HTTP 403 |
| Reviewer attempts submission | HTTP 403 |
| Request without authentication | HTTP 401 |
| Approval using a stale revision | HTTP 409 |
| Repeat creation with the same idempotency key and payload | Existing request returned |
| Reuse an idempotency key with different request data | HTTP 409 |
| Approve a second exception for the same mortgage | HTTP 409 |

## 4. Idempotency and Database Validation

I tested concurrent request creation using two PowerShell jobs with the same idempotency key.

Both requests returned the same request identifier. A database query confirmed that only one matching request had been created.

I also tested the prevention of multiple approved exceptions for a mortgage application.

After attempting a conflicting approval, I verified that the request remained pending and that no review decision had been recorded for its current revision.

The following query was used to check for duplicate approved exceptions:

```sql
SELECT mortgage_application_id,
       COUNT(*) AS approved_count
FROM pricing_exception_request
WHERE status = 'APPROVED'
GROUP BY mortgage_application_id
HAVING COUNT(*) > 1;
```

The query returned no rows.

## 5. End-to-End Browser Testing

I added a separate demonstration mortgage application, APP-1003, to test the complete workflow through the browser.

The workflow was:

1. Log in as a manager.
2. Create a request for a 35 basis point discount.
3. Submit the request.
4. Log in as a reviewer and decline it.
5. Log in as the manager and revise the discount to 25 basis points.
6. Resubmit the request.
7. Log in as the reviewer and approve it.
8. Inspect the revision history and final request status.

The final request was approved at revision 2, while the original declined revision remained available in the history.

## 6. AI Assessment Testing

I manually tested the optional AI feature from both manager and reviewer interfaces.

The tests included:

- Assessing a proposed discount before creating a request.
- Assessing an existing pending revision.
- Identifying missing information in a competing bank offer.
- Checking deterministic numerical policy results.
- Confirming that AI assessment does not change request status.
- Disabling AI and continuing the manual review workflow.

The language model produced inconsistent numerical interpretations during early experiments. I addressed this by moving numerical policy checks into Java.

Further details are available in [AI Assessment](ai-assessment.md).

## 7. Remaining Testing Work

The current tests provide useful coverage of the core workflow, but they are not intended to represent complete production-level verification.

Given more time, I would add:

- Automated integration tests against PostgreSQL using Testcontainers.
- Automated JWT authentication and authorization tests.
- Concurrent approval and decline tests.
- Automated browser-based end-to-end tests.
- Dedicated automated tests for the AI assessment service.
- AI service timeout and actual model outage tests.
- Performance and load testing.

The AI-disabled scenario was tested manually. An actual Ollama service outage was not separately verified.

The automated test suite does not establish full coverage of database concurrency, browser behavior or AI output quality.