# daily-planner-notifier
Notification microservice for Daily Planner: generates and emails daily student summaries (schedule, calendar events, top reminders, and weather) using Quarkus Scheduler, Quarkus Mailer, and MicroProfile REST Client.

## About this repository
`daily-planner-notifier` prepares and delivers daily summaries via email. It fetches user data and daily overviews from the `daily-planner` microservice over an internal REST API authenticated with `X-Service-Key`, formats them into plain-text emails, and sends them either automatically on a daily schedule (07:00 `Europe/Ljubljana`) or on demand via REST endpoints.

## Requirements
- Java 25 or newer
- Maven 3.9 or newer

## Modules
- `daily-planner-notifier-cdi`: Core business logic (`SummaryServiceImpl`), scheduled job (`DailySummaryScheduler`), `PlannerClient` REST client, domain models, and custom exceptions.
- `daily-planner-notifier-rest`: REST layer (`SummaryResource`), OpenAPI contract generation, and Quarkus runtime configuration (`application.properties`).

## Configuration
Key environment variables / properties:
- `PLANNER_API_URL`: Base URL of the `daily-planner` service (default in dev: `http://localhost:8080`).
- `NOTIFIER_SERVICE_KEY`: Shared secret sent in the `X-Service-Key` header to `daily-planner`.
- `MAIL_USERNAME` / `MAIL_PASSWORD`: SMTP credentials (e.g., Gmail App Password). In `%dev` mode, `quarkus.mailer.mock=true` is enabled so no real emails are sent.
- `notifier.scheduler.cron`: Cron expression for the daily job (default: `0 0 7 * * ?`, set to `off` in `%test` profile).

## Build & Run
```bash
# Build all modules
mvn -B clean verify

# Run in dev mode (from the rest module)
mvn -f daily-planner-notifier-rest/pom.xml quarkus:dev
