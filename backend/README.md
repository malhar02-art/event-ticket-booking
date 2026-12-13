# Local MySQL setup

Use MySQL 8 on localhost port 3306 and Java 17 or newer. Run the commands below from the backend directory in PowerShell.

1. Run `setup-mysql.sql` once in MySQL Workbench as an administrator. The CREATE USER result contains a generated password. If the account already exists, use its existing credentials.
2. Save the following in `backend/application-local.properties` with your password. Escape any literal backslash as two backslashes. Git ignores this file. Keep it private, including when sharing the project outside Git.

   ```properties
   spring.datasource.username=event_booking_app
   spring.datasource.password=
   ```

3. Verify the selected database and start the application.

   ```powershell
   .\mvnw.cmd "-Dspring.profiles.active=local" "-Dtest=EventBookingApplicationTests" test
   .\mvnw.cmd "-Dspring-boot.run.profiles=local" spring-boot:run
   ```

In IntelliJ, set the active Spring profile to `local`. Alternatively, set DB_USERNAME and DB_PASSWORD without the local profile.

Run the full suite with `.\mvnw.cmd test` and Docker running. The default integration test uses an isolated MySQL container. Reserve the local profile for the connection check and development.

Flyway applies pending migrations on startup, including during the local connection test. Use MySQL 8.0.16 or later for enforced CHECK constraints. Store event and booking times in UTC. Add new versioned migrations for schema changes once V1 has run.

## Interactive API documentation

1. Start the backend and open [Swagger UI](http://localhost:8080/swagger-ui.html).
2. Under Auth, use **Try it out** and **Execute** on registration and login. Use the same email and password for both.
3. Copy the login response's `token` value. Click **Authorize** and paste the token without a Bearer prefix.
4. Execute `GET /api/auth/me` to confirm the account. Admin operations require an account with the ADMIN role. Requests made in Swagger modify the configured database.

The UI and [OpenAPI JSON](http://localhost:8080/v3/api-docs) are public. To disable documentation in a deployment, set `springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false`.

## Error responses

The API returns `application/problem+json` for request errors. Use the HTTP status and the optional field-level `errors` map when displaying validation failures. For example, an empty registration request returns HTTP 400.

```json
{
  "status": 400,
  "title": "Bad Request",
  "detail": "Correct the invalid fields and try again.",
  "instance": "/api/auth/register",
  "errors": {
    "email": "must not be blank",
    "name": "must not be blank",
    "password": "must not be blank"
  }
}
```

## Authentication

Send JSON with `Content-Type: application/json`.

| Request | Body | Success |
| --- | --- | --- |
| POST /api/auth/register | name, email, password | 201 with email and USER role |
| POST /api/auth/login | email, password, optional portal (USER or ADMIN) | 200 with a token field |
| GET /api/auth/me | None | 200 with the authenticated email and current role |

Passwords require at least eight characters and must fit within 72 UTF-8 bytes. Public registration always creates a USER. Admin privileges must be assigned separately by a trusted database administrator.

Send `Authorization: Bearer <token>` on protected requests. Tokens expire after one hour. The portal selects the intended sign-in experience. A mismatch returns 403 and never changes account permissions. The application reads the account role from MySQL on each authenticated request. Both roles can browse and search. Event creation, edits, deletion and seat additions require ADMIN. Booking, personal history and cancellation require USER. Only the booking owner can cancel.

For local development the application generates a signing key on startup. Restarting invalidates previously issued tokens. For persistent sessions across restarts or multiple instances, supply the same `JWT_SECRET` environment variable to each instance using a Base64-encoded random key of at least 32 bytes. Keep the secret out of source control.

Run `.\mvnw.cmd "-Dspring.profiles.active=local" "-Dtest=AuthIntegrationTests" test` to test registration, login and route permissions against local MySQL. Test transactions roll back after each test.

## Event management

All routes require a bearer token. Public registration creates a USER. Use an ADMIN account for changes.

| Method and path | Access | Result |
| --- | --- | --- |
| GET /api/events | Signed in | Upcoming events ordered by start time and ID |
| GET /api/events/search | Signed in | Upcoming events matching every supplied filter |
| POST /api/events | ADMIN | 201 with the new event and generated ID |
| PUT /api/events/{id} | ADMIN | 200 with the updated event |
| POST /api/events/{id}/add-seats | ADMIN | 200 with the increased seat count |
| DELETE /api/events/{id} | ADMIN | 204 on deletion |

Use this JSON shape for POST and PUT. The start time is UTC, written without an offset. PUT replaces all editable fields, including the available seat count. To increase inventory relative to its current value, use the add-seats endpoint with `{"seats":50}`.

```json
{
  "eventCode": "JAZZ-2030",
  "name": "Jazz Night",
  "venue": "City Hall",
  "category": "Music",
  "startsAt": "2030-06-01T18:30:00",
  "ticketPrice": 12.50,
  "availableSeats": 100
}
```

Example search request

```http
GET /api/events/search?name=jazz&venue=hall&category=music&from=2030-06-01&to=2030-06-30&minPrice=0&maxPrice=25
```

Name and venue use literal substring matching. Category uses an exact match. All three ignore case. Dates are inclusive UTC calendar days and price bounds are inclusive. Sold-out events stay visible until their start time.

Invalid input returns 400. Missing authentication returns 401 and insufficient privileges return 403. Unknown event IDs return 404. Duplicate event codes and attempts to delete events with booking history return 409.

Run the event tests from the backend directory with `.\mvnw.cmd "-Dspring.profiles.active=local" "-Dtest=EventIntegrationTests" test`.

## Ticket bookings

Send the bearer token with every request. The token identifies the account.

| Request | Success |
| --- | --- |
| POST /api/events/{id}/book with `{"tickets":2}` | 201 with the confirmed booking and total price |
| GET /api/bookings/me | 200 with personal booking history, newest first |
| POST /api/bookings/{id}/cancel | 200 with the cancelled booking |

The ticket count must be a positive integer within the available inventory. The service locks the event row while reserving seats and records the total at purchase time. A later price change leaves that total intact. Only the owner may cancel, once, before the event starts. Cancellation restores the original ticket count. A missing booking or a booking owned by another account returns 404.
