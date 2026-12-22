# Team Access Control API

A backend REST API for multi-tenant team access control: users sign up, create organizations, add teammates, and every action is checked against the caller's **role and its permissions**. Built with Spring Boot, PostgreSQL and Redis.

There is no frontend. Swagger UI is the interactive demo.

## Features

- **Authentication**: signup and login with BCrypt-hashed passwords; stateless JWT access tokens (15 minutes).
- **Refresh tokens with rotation**: 7-day refresh tokens, stored only as a SHA-256 hash, revoked on use and on logout.
- **Organizations and memberships**: a user can belong to many organizations; the role lives on the membership, not on the user.
- **Role-based access control (RBAC)**: roles (`owner`, `admin`, `member`, `viewer`) map to permissions through a database join table, so changing what a role can do is a data change, not a code change.
- **Audit logs**: organization creation, member added and member removed are recorded in the same transaction as the action.
- **Rate limiting**: login and signup are limited per client IP using a Redis counter (10 requests per minute by default). It fails open if Redis is down.
- **Consistent errors**: every error returns the same JSON shape.
- **Versioned schema**: Flyway migrations; Hibernate only validates.

## Tech stack

Java 21, Spring Boot 4, Spring Security, Spring Data JPA, PostgreSQL 16, Flyway, Redis 7, jjwt, springdoc-openapi (Swagger UI), JUnit 5 and Mockito, Docker Compose.

## Run it locally

Requirements: JDK 21 and Docker.

```bash
docker compose up -d          # PostgreSQL on 5434, Redis on 6379
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

The app starts on **http://localhost:8082** and Flyway creates the schema on first start.

Swagger UI: **http://localhost:8082/swagger-ui.html**. Sign up and log in, copy the `accessToken`, click **Authorize** and paste it.

Run the unit tests with `./mvnw test`.

## Roles and permissions

| Permission | owner | admin | member | viewer |
|---|:-:|:-:|:-:|:-:|
| org:view | yes | yes | yes | yes |
| org:delete | yes | | | |
| member:view | yes | yes | yes | yes |
| member:add | yes | yes | | |
| member:remove | yes | yes | | |
| resource:read | yes | yes | yes | yes |
| resource:write | yes | yes | yes | |
| resource:delete | yes | yes | | |
| audit:view | yes | yes | | |

Extra rules enforced in the service layer:

- Only an **owner** can assign the `owner` or `admin` role, and only an owner can remove an owner or an admin.
- An organization can never lose its **last owner**.
- Users who are not members of an organization get **404**, so its existence is not revealed.

## API overview

| Method | Path | Needs |
|---|---|---|
| POST | `/api/auth/signup` | - |
| POST | `/api/auth/login` | - |
| POST | `/api/auth/refresh` | refresh token |
| POST | `/api/auth/logout` | refresh token |
| GET | `/api/me` | valid access token |
| POST | `/api/organizations` | valid access token |
| POST | `/api/organizations/{orgId}/members` | `member:add` |
| GET | `/api/organizations/{orgId}/members` | `member:view` |
| DELETE | `/api/organizations/{orgId}/members/{userId}` | `member:remove` |
| GET | `/api/organizations/{orgId}/audit-logs` | `audit:view` |

### Status codes

| Code | Meaning here |
|---|---|
| 400 | Validation failed or malformed body |
| 401 | Missing, invalid or expired token; wrong credentials |
| 403 | Authenticated, but the role lacks the permission |
| 404 | Organization, member or user not found (or the caller is not in the organization) |
| 409 | Conflict: email taken, already a member, last owner |
| 429 | Rate limit exceeded |

Error shape:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "timestamp": "2026-12-22T16:30:00Z",
  "fieldErrors": { "password": "size must be between 8 and 72" }
}
```

## Example (PowerShell)

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/auth/signup -ContentType 'application/json' -Body '{"email":"owner@example.com","password":"Passw0rd123"}'
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/auth/login -ContentType 'application/json' -Body '{"email":"owner@example.com","password":"Passw0rd123"}'
$t = $login.accessToken
$org = Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/organizations -Headers @{Authorization="Bearer $t"} -ContentType 'application/json' -Body '{"name":"Acme"}'
Invoke-RestMethod -Uri "http://localhost:8082/api/organizations/$($org.id)/members" -Headers @{Authorization="Bearer $t"}
```

## Design decisions

- **Permissions in the database.** `roles`, `permissions` and a `role_permissions` join table (many-to-many). Endpoints ask "does this role have `member:add`?" and never "is this an admin?".
- **Role on the membership.** One user can be owner of one organization and viewer in another.
- **Refresh tokens are hashed.** The database stores a SHA-256 hash, so a leaked table cannot be replayed. Using a refresh token revokes it and issues a new one.
- **Duplicates are checked twice.** The service checks first to return a clean 409; the database `UNIQUE` constraint is the safety net for race conditions.
- **Audit rows share the transaction** of the action they describe, so there is never an action without a log or a log without an action.
- **Fail-open rate limiting.** A Redis outage should not lock everyone out of login.

## Project layout

```
auth/          signup, login, JWT service and filter, refresh and logout
sessions/      refresh-token storage and rotation
user/          user entity and /api/me
organization/  organizations, memberships, roles, permissions, member endpoints
audit/         audit log entity, service and endpoint
ratelimit/     Redis rate-limit filter
common/        shared error response and exception handler
config/        Spring Security and OpenAPI configuration
db/migration/  Flyway SQL migrations (V1 ... V7)
```

## Known limitations

- Fixed-window rate limiting allows short bursts at window boundaries; a sliding window or token bucket would be smoother.
- Access tokens cannot be revoked before they expire (15 minutes); only refresh tokens can.
- Dev secrets live in `application.yml`; a real deployment would read them from environment variables.
- Test coverage is limited to the authentication and JWT units.
