# Event Ticket Booking

This assessment project uses Java 17, Spring Boot and MySQL. The backend supports registration, JWT login, event search and administrator event management. Ticket booking and the React frontend are in development.

See the [backend guide](backend/README.md) for local MySQL setup, running the API, testing and example requests.

## Development history

The commits marked red contain tests that fail before the feature exists. The following green commits implement the behavior. Refactoring commits preserve the passing tests. Run the suite at the current tip of main.

## My AI Usage

I used OpenAI Codex in IntelliJ to scaffold the backend, write integration tests, implement the repositories and APIs, and diagnose Maven and Spring profile issues. The tests helped distinguish problems in the application from problems in my local IDE setup. For example, the backend passed its Maven tests while IntelliJ still failed to import dependencies.
