
# ADR-002: Quarkus Scheduler for Automated Daily Summaries

- **Status:** Accepted
- **Date:** 2026-12-25
## Context
The **Notifier** microservice needs to automatically generate and email daily planner summaries to all users every morning (07:00 `Europe/Ljubljana`), without requiring manual HTTP triggers. We need a reliable way to schedule this recurring background job while keeping local development, automated testing, and deployment simple.

## Decision
We will use the **Quarkus Scheduler** extension (`quarkus-scheduler`) with a `@Scheduled` cron job (`DailySummaryScheduler`) inside the `daily-planner-notifier-cdi` module, configured via `application.properties` (`notifier.scheduler.cron`) with timezone `Europe/Ljubljana` and disabled during automated tests (`%test.notifier.scheduler.cron=off`).

## Consequences
### Positive
* Zero external scheduling infrastructure required (no separate CronJob or external job runner needed to run the service locally or in Docker).
* Native integration with Quarkus CDI beans (`SummaryService`, `PlannerClient`) and configuration profiles (`%dev`, `%test`, `%prod`).
* Built-in timezone support (`Europe/Ljubljana`) and easy disabling in tests via `cron=off` to prevent flaky test runs.

### Negative
* If multiple replicas of `daily-planner-notifier` are deployed simultaneously, each instance would trigger the scheduled job unless coordinated (e.g., with a single replica, distributed lock, or migrating the trigger to a Kubernetes `CronJob`).
* Missed runs during service downtime are not automatically replayed without adding persistent job tracking.
