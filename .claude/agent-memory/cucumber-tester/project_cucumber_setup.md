---
name: cucumber-setup-facts
description: Verified Cucumber setup facts for ecom-api (versions, glue layout, gotchas)
metadata:
  type: project
---

Cucumber 8.1.0 (targets JUnit 6; Spring Boot 4.2.0 brings JUnit 6.1.3) is in pom.xml via `cucumber.version`. Suite, Spring config, ScenarioContext (scenario scoped, MockMvc + flush/clear) and steps (TransactionHooks, CommonSteps, OrderSteps) live in `src/test/java/com/ynshb/ecom/cucumber/`. Reuse CommonSteps for status/message/field checks.

OpenApiSpecTest fails on branch feature/claude-commands-and-readiness-skill (products/count in openapi.yaml, no controller): known, unrelated.
`@SelectClasspathResource("features")` logs a non-critical JUnit warning; scenarios still run.
**How to apply:** check the scenario count in the Maven output matches the features written.
