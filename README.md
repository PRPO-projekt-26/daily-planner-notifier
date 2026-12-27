# daily-planner-notifier
Notification microservice for Daily Planner: generates and emails daily planner summaries (schedule, events, reminders, weather) using Quarkus Scheduler and OpenAPI.

## About this repository
`daily-planner-notifier` is responsible for preparing and delivering daily student summaries (schedule, calendar events, earliest reminders, and weather) via email. It is designed to run on scheduled triggers managed by Quarkus Scheduler, while exposing a minimal REST contract and health checks.

## Requirements
- Java 25 or newer
- Maven 3.9 or newer

## Modules
- `notifier-cdi`: CDI module placeholder for future domain/use-case logic
- `notifier-rest`: REST layer, OpenAPI contract generation

## Build
```bash
mvn -B clean verify
```