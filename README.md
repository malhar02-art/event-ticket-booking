# Encore · Event Ticket Booking

Encore is a responsive React and Tailwind CSS single-page application backed by Java 17, Spring Boot and MySQL. Users can register, sign in, search events, book tickets, view their history and cancel upcoming bookings. Administrators can manage events and add seats.

![Encore event discovery with three temporary test events](docs/screenshots/events.png)

[Sign in](docs/screenshots/login.png) · [Mobile discovery](docs/screenshots/mobile-events.png) · [Choose tickets](docs/screenshots/purchase.png) · [Admin dashboard](docs/screenshots/admin.png)

## Run locally

See the [backend guide](backend/README.md) for local MySQL setup, running the API, testing and example requests.

Start Spring Boot on port 8080. In a second terminal at the repository root, use Node.js 22.12+ or 24 and npm.

```sh
cd frontend
npm ci
npm run dev
```

Open the URL printed by Vite (normally http://localhost:5173). Development and preview requests to `/api` are proxied to Spring Boot. For deployment, serve the contents of `frontend/dist` and forward `/api` to the backend on the same origin.

Register an account. A fresh database has no events. To create the first event, a local database administrator can promote a dedicated test account after registration. Replace the example email with the exact account you control.

```sql
UPDATE event_booking.users SET role = 'ADMIN' WHERE email = 'your-test-account@example.com';
```

Sign out, select **Admin** and sign in with the promoted account. Select **Manage events → New event** and choose a future start time. The form converts local time to UTC. Prices are displayed in INR.

In a separate private browser window, select **User** and sign in with a different regular account. Both accounts share the same event list. Return to the **Events** tab to refresh it. Name and venue accept partial matches. Date filters use inclusive UTC days. A regular user can book tickets under **Events** and cancel eligible tickets under **My bookings**. Admins manage inventory and cannot book tickets.

## Frontend test report

All 12 Vitest and React Testing Library tests passed. Run `npm test` and `npm run build` in `frontend`. These tests use simulated API responses for role-specific authentication, filters, tab refresh, availability, purchases, cancellations, session expiry and event administration.

Browser checks used Spring Boot and MySQL with temporary records. Two tickets reduced availability from 128 to 126. Cancellation restored 128 seats, and adding 25 seats raised the count to 153. The screenshots show the temporary events before cleanup.

## Visual assets

The [concert photograph](https://unsplash.com/photos/Rl-PCWA9Szs) is by Jérôme Kindt. Category images are from Unsplash and chosen by event category. [Music](https://images.unsplash.com/photo-1470229722913-7c0e2dbbafd3) · [Sports](https://images.unsplash.com/photo-1461896836934-ffe607ba8211) · [Theatre](https://images.unsplash.com/photo-1503095396549-807759245b35) · [Conference](https://images.unsplash.com/photo-1540575467063-178a50c2df87) · [Festival](https://images.unsplash.com/photo-1501386761578-eac5c94b800a)

With the backend running, open [Swagger UI](http://localhost:8080/swagger-ui.html) to explore the 12 operations or download the [OpenAPI JSON](http://localhost:8080/v3/api-docs).

## Development history

The commits marked red contain tests that fail before the feature exists. The following green commits implement the behavior. Refactoring commits preserve the passing tests. Run the suite at the current tip of main.

## Backend test report

The December 13, 2026 run against local MySQL passed all 41 tests with no failures, errors or skips. The suite covers the schema and entities (6), repositories (6), authentication and authorization (4), the two-account event lifecycle (1), events (10), booking endpoints (6), concurrent booking (1), error handling (5) and OpenAPI documentation (2). The concurrency test starts two transactions for a single remaining seat and verifies that only one booking succeeds.

To reproduce the run after [local setup](backend/README.md), run `.\mvnw.cmd "-Dspring.profiles.active=local" test` from the backend directory. Maven writes the reports to `backend/target/surefire-reports/`.

## My AI Usage

I used OpenAI Codex to write frontend tests, implement the React screens, verify layouts in Chrome and document the results. Running the admin tests caught a dialog that stayed busy when editing immediately after creating an event. The browser checks then verified the seat changes against MySQL.

I used OpenAI Codex in IntelliJ to scaffold the backend, write integration tests, implement the repositories and APIs, and diagnose Maven and Spring profile issues. The tests helped distinguish problems in the application from problems in my local IDE setup. For example, the backend passed its Maven tests while IntelliJ still failed to import dependencies.
