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
