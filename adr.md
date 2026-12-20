# ADR-001: Java, Quarkus, and Maven as Backend Stack

**Status:** Accepted

## Context
We are building the **Notifier** service in Java to consume asynchronous messages (e.g., from RabbitMQ) and send notifications via email. 

## Decision
We will build the Notifier service using **Java**, **Quarkus** as the application framework, and **Maven** as the build and dependency management tool.

## Consequences
### Positive
* Fast developer mode (live reload) and native-ready optimizations with lower memory consumption.
* Strong support for standard APIs (CDI, Jakarta REST) and seamless integration with messaging systems like RabbitMQ via Quarkus extensions.
* Consistent, well-known project structure and build lifecycle with Maven.

### Negative
* Fewer community examples and Stack Overflow answers compared to Spring Boot.

