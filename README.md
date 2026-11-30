# Cinema Booking — Spring Boot Edition

A cinema seat-booking API in **Java 21 / Spring Boot 4**, with **Spring Data JPA on PostgreSQL**, **JWT login**, and **optimistic locking** so a seat can never be booked twice. A **React** frontend is served from the same container. The REST API is documented with **OpenAPI / Swagger UI**. Tests use **JUnit 5 + Testcontainers** against a real PostgreSQL.

It ports my earlier ASP.NET Core + React cinema project to the Spring stack.

**Live:** https://cinema-booking-c6ja.onrender.com · [Swagger UI](https://cinema-booking-c6ja.onrender.com/swagger-ui.html) (free Render instance, so the first request after it sleeps takes about 50 s)

**Headline:** 100 users send `POST /book` for the same seat at the same moment. Exactly **1 gets `201`** and **99 get `409`**. This was checked for 5 seats in a row (`ConcurrentBookingTest`) and against the Docker Compose stack (`scripts/race.mjs`).

## Stack

| Layer | Tech |
|---|---|
| API | Spring Boot 4.0 (Web MVC), Bean Validation, ProblemDetail errors |
| Data | Spring Data JPA (Hibernate 7), PostgreSQL 17, Flyway migrations |
| Auth | Spring Security OAuth2 Resource Server, HS256 JWT (Nimbus), BCrypt |
| Docs | springdoc-openapi 3 → `/swagger-ui.html`, `/v3/api-docs` |
| Tests | JUnit 5, AssertJ, Testcontainers 2 (`@ServiceConnection` PostgreSQL) |
| Frontend | React 19 + Bootstrap 5 (built into the jar's `/static`) |
| Ops | Multi-stage Dockerfile, Docker Compose, Render blueprint, GitHub Actions CI |

## How double booking is prevented

Each screening gets one `seat` row for every (row, seat) position in its room. Each seat row has a `@Version` column:

```java
@Entity class Seat {
    @ManyToOne AppUser bookedBy;   // null = free
    @Version long version;
}
```

Booking a seat works like this (`BookingService.book`):

1. Read the seat. If `bookedBy != null`, return **409 `ALREADY_BOOKED`**.
2. Set `bookedBy` and call `saveAndFlush`. Hibernate runs
   `UPDATE seat SET booked_by=?, version=version+1 WHERE id=? AND version=?`.
3. If two requests both read the seat while it was free, only the first `UPDATE` matches a row. The second updates 0 rows. Hibernate then throws `ObjectOptimisticLockingFailureException`, which becomes **409 `VERSION_CONFLICT`**.

No row locks are held, and no request waits for another. The `UNIQUE (screening_id, row_no, seat_no)` constraint is a safety net in the schema.

User profiles work the same way. `PUT /api/users/me` sends back the `version` the client last saw. If someone saved in between, the answer is 409.

## Measured result

`mvn verify` → `ConcurrentBookingTest` (100 users, 5 seats, all requests released together by a latch):

```
seat 1-1: {409=99, 201=1}, 409 reasons {ALREADY_BOOKED=99}
seat 1-2: {201=1, 409=99}, 409 reasons {ALREADY_BOOKED=90, VERSION_CONFLICT=9}
seat 1-3: {201=1, 409=99}, 409 reasons {VERSION_CONFLICT=9, ALREADY_BOOKED=90}
seat 1-4: {201=1, 409=99}, 409 reasons {VERSION_CONFLICT=7, ALREADY_BOOKED=92}
seat 1-5: {201=1, 409=99}, 409 reasons {ALREADY_BOOKED=90, VERSION_CONFLICT=9}
total: 5 seats x 100 requests, 34 lost on @Version check
Tests run: 19, Failures: 0, Errors: 0
```

`VERSION_CONFLICT` requests are the real races: they read the seat while it was free, and the `@Version` check stopped them. The rest came in after the winner had committed. Every booked seat ends with `version = 1`, so it was written exactly once.

Against the Docker Compose stack (`node scripts/race.mjs http://localhost:8080 100`):

```
screening 1: firing 100 parallel bookings for row 1, seat 1 at http://localhost:8080
done in 245 ms
status codes : { '201': 1, '409': 99 }
409 reasons  : { VERSION_CONFLICT: 9, ALREADY_BOOKED: 90 }
seat 1-1     : booked
PASS: exactly 1 of 100 requests booked the seat
```

The same script against the live Render deployment (`node scripts/race.mjs https://cinema-booking-c6ja.onrender.com 100`, 2026-11-30) also gave **PASS**: 1 request got `201` and 99 got `409`.

## Run it

**Docker Compose** (app + PostgreSQL):

```bash
docker compose up --build
# http://localhost:8080             React app   (admin / admin123)
# http://localhost:8080/swagger-ui.html
node scripts/race.mjs http://localhost:8080 100
```

**Dev mode:** start PostgreSQL (`docker compose up db`), run `mvn spring-boot:run`, then `cd frontend && npm start`. The React dev server on port 3000 proxies `/api` to port 8080.

**Tests:** run `mvn verify`. Docker is needed, because Testcontainers starts `postgres:17-alpine`.

## Configuration

| Env var | Default | Meaning |
|---|---|---|
| `DB_HOST` `DB_PORT` `DB_NAME` `DB_USER` `DB_PASSWORD` | `localhost` `5432` `cinema` `cinema` `cinema` | PostgreSQL |
| `JWT_SECRET` | dev-only value | HS256 key, ≥ 32 bytes. **Set it in production.** |
| `JWT_TTL` | `2h` | Token lifetime |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | `admin` / `admin123` | Admin account, created on first start |
| `PORT` | `8080` | HTTP port (Render sets this) |

## Deploy (Render)

`render.yaml` is a Render Blueprint. It sets up a Docker web service and a free PostgreSQL database, and wires the DB settings in. Steps: **New → Blueprint → this repo**, Render generates `JWT_SECRET` and `ADMIN_PASSWORD`. You can see the admin password under the service's **Environment** tab.

## API

| Method | Path | Auth |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | — |
| GET / PUT / DELETE | `/api/users/me` | user |
| GET | `/api/cinemas`, `/api/screenings`, `/api/screenings/{id}` | — |
| GET | `/api/screenings/{id}/seats` (with a token, your seats show `mine: true`) | optional |
| POST | `/api/screenings/{id}/seats/book`, `/seats/release` | user |
| POST / DELETE | `/api/screenings`, `/api/screenings/{id}` | admin |

Errors use RFC 9457 `ProblemDetail` with an extra `reason` field (`ALREADY_BOOKED`, `VERSION_CONFLICT`, `NOT_YOUR_SEAT`, `BAD_CREDENTIALS`, …).

## Layout

```
src/main/java/com/cinema/booking/
  auth/       register, login, JWT issuing
  user/       profile (versioned), admin seeder
  screening/  cinemas, screenings, seat map
  seat/       Seat entity + BookingService (optimistic locking)
  config/     security, OpenAPI, properties
src/main/resources/db/migration/   Flyway schema + seeded rooms
src/test/java/...                  Testcontainers API tests + concurrency test
frontend/                          React app
scripts/race.mjs                   concurrency check against any running server
```
