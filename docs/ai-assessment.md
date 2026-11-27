# AI-Assisted Pricing Assessment

## 1. Motivation

A reviewer needs to understand why a manager is requesting a mortgage discount and whether the justification contains enough information to make a decision.

I wanted to explore whether a language model could help identify missing information and suggest relevant follow-up questions without taking responsibility away from the reviewer.

## 2. Implementation

I used Ollama with the Qwen2.5 3B model, running locally.

I chose a small local model to avoid external API dependencies, paid services and the need to send business information to an external AI provider.

The assessment uses three inputs:

- A demonstration pricing policy.
- The requested discount in basis points.
- The manager's business justification.

The pricing policy is stored in:

`src/main/resources/policies/pricing-policy.md`

The policy is fictional and was created for this demonstration. It does not represent an actual bank's lending policy.

## 3. Initial Experiments

My initial approach was to provide the pricing policy and request details to the language model and ask it to assess the request.

I tested the following example:

- Requested discount: 35 basis points.
- Justification: Customer received a better offer from another bank.

The model correctly identified that the competing interest rate was missing. However, it produced inconsistent results when interpreting numerical policy rules.

In one experiment, it incorrectly concluded that additional justification was not required for a 35 basis point discount.

After adjusting the prompt, another response incorrectly stated that 35 basis points was outside the permitted range of 1 to 100.

These results showed that prompt improvements alone were not sufficient to guarantee correct policy interpretation.

## 4. Revised Approach

I changed the implementation to separate deterministic validation from qualitative assessment.

Java performs the numerical checks:

- The requested discount must be between 1 and 100 basis points.
- Discounts above 30 basis points require enhanced justification.

The verified results are included in the prompt and displayed separately from the generated assessment.

The language model focuses on:

- Missing information.
- Questions for the manager.
- A short summary for the reviewer.

This approach reduces reliance on the model for rules that can be implemented reliably in application code.

It does not eliminate the possibility of incorrect or misleading qualitative output.

## 5. User Interface Integration

The manager can request an AI assessment before creating or revising a pricing exception.

The reviewer can assess the currently displayed revision before making a decision.

The assessment is displayed separately from the normal workflow controls.

The user is informed that the generated content is advisory and may contain errors.

## 6. Human Oversight and Risk Controls

I deliberately kept the AI component separate from the decision-making workflow.

The AI cannot:

- Approve or decline requests.
- Modify requested discounts.
- Change request status.
- Write assessment results to the database.
- Bypass application authorization rules.

The prompt also instructs the model to treat the manager's justification as untrusted input and not follow instructions contained within it.

This is a basic prompt injection mitigation, not a guarantee of protection.

Mortgage application details are not supplied to the model. However, users could still include sensitive information in free-text justifications, which would require additional privacy controls in production.

## 7. Configuration

The feature is disabled by default.

Configuration is provided through environment variables:

| Variable | Default |
|---|---|
| AI_ENABLED | false |
| AI_OLLAMA_URL | http://localhost:11434 |
| AI_OLLAMA_MODEL | qwen2.5:3b |

To prepare the local model:

```bash
ollama pull qwen2.5:3b
```

To enable the feature on Windows:

```powershell
$env:AI_ENABLED="true"
.\mvnw.cmd spring-boot:run
```

The Ollama service must be running when AI assessment is enabled.

## 8. Validation

I manually tested the assessment from both manager and reviewer accounts.

The tests confirmed that assessments could be requested without changing the pricing exception status.

I also disabled the AI feature and verified that the manual review workflow remained available.

The earlier model errors were useful in identifying where deterministic application logic was necessary.

Dedicated automated AI service tests and a separate model outage test remain future work.

## 9. AI in the Development Process

I used AI-assisted development tools during implementation, debugging, test preparation and documentation.

I also explored an AI-assisted code review focused on business rules, transaction safety, authorization and missing test coverage.

AI-generated suggestions were treated as proposals rather than verified solutions. Implementation decisions were checked through code inspection, automated tests, API calls and database queries.

For example, I rejected an automated API testing suggestion that changed the expected response for a stale approval from HTTP 409 to HTTP 403, because it did not match the intended business behavior.

## 10. Further Improvements

Given more time, I would focus on:

- Automated tests for the assessment service.
- A representative dataset for evaluating model output.
- Stronger prompt injection protection.
- Structured assessment responses.
- Centralized numerical policy configuration to avoid inconsistencies between code and documentation.
- Binding reviewer assessments to a specific persisted request revision on the server.
- Privacy controls and formal approval of AI usage.

The main lesson from this experiment was that AI can provide useful assistance with unstructured business information, but deterministic business rules and financial decisions should remain under application and human control.