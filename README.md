### Cosmetics shop Backend

Technologies:
- Java 25
- Spring Boot 4
- Spring Data JPA
- PostgreSQL
- Okta Auth0

#### Configuration

| Profile | Used for | Database |
|---------|----------|----------|
| `dev`   | local development, default for `./gradlew bootRun` | `localhost:5432/cosmeticsShopDB`, override with `DB_*` |
| `test`  | automated tests | Testcontainers (needs Docker) |
| `prod`  | deployment | `DB_*` variables, no defaults |

Outside `bootRun` (IDE, jar) set the profile yourself: `SPRING_PROFILES_ACTIVE=dev`.

| Variable | Required in |
|----------|-------------|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | `prod` |
| `CORS_ALLOWED_ORIGINS` | `prod` |
| `AUTH0_DOMAIN`, `AUTH0_AUDIENCE` | `dev`, `prod` (in `dev` they can also be set in a git-ignored `auth0.properties`) |
