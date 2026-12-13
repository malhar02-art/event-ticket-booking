# Event Ticket Booking

This assessment project uses Java 17, Spring Boot and MySQL. Users can register, sign in, search events, book tickets, view their history and cancel upcoming bookings. Administrators can manage events and add seats. The React frontend is pending.

See the [backend guide](backend/README.md) for local MySQL setup, running the API, testing and example requests.

With the backend running, open [Swagger UI](http://localhost:8080/swagger-ui.html) to explore the 12 operations or download the [OpenAPI JSON](http://localhost:8080/v3/api-docs).

## Development history

The commits marked red contain tests that fail before the feature exists. The following green commits implement the behavior. Refactoring commits preserve the passing tests. Run the suite at the current tip of main.

## Backend test report

The December 13, 2026 run against local MySQL passed all 40 tests with no failures, errors or skips. The suite covers the schema and entities (6), repositories (6), authentication and authorization (4), events (10), booking endpoints (6), concurrent booking (1), error handling (5) and OpenAPI documentation (2). The concurrency test starts two transactions for a single remaining seat and verifies that only one booking succeeds.

To reproduce the run after [local setup](backend/README.md), run `.\mvnw.cmd "-Dspring.profiles.active=local" test` from the backend directory. Maven writes the reports to `backend/target/surefire-reports/`.

## My AI Usage

I used OpenAI Codex in IntelliJ to scaffold the backend, write integration tests, implement the repositories and APIs, and diagnose Maven and Spring profile issues. The tests helped distinguish problems in the application from problems in my local IDE setup. For example, the backend passed its Maven tests while IntelliJ still failed to import dependencies.
