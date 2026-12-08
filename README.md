# URL Shortener

A REST service that turns long URLs into short links, redirects visitors, and tracks clicks.

**Stack:** Java 17, Spring Boot 3, Spring Data JPA, PostgreSQL, Flyway, Redis (cache), Docker, JUnit 5, Mockito

## Features
- Create short links (random 7-char Base62 code or custom alias)
- Optional expiry (`expiresInDays`); expired links return `410 Gone`
- `302` redirect on `GET /{code}`
- Click statistics per link (atomic SQL counter)
- Redis cache for the hot redirect path
- Input validation and consistent error responses (RFC 7807 `ProblemDetail`)
- OpenAPI / Swagger UI

## Run
```bash
docker compose up --build
```
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

## API
```bash
# create
curl -X POST localhost:8080/api/urls -H 'Content-Type: application/json' \
  -d '{"originalUrl":"https://github.com","customAlias":"gh","expiresInDays":30}'

# redirect
curl -i localhost:8080/gh

# stats
curl localhost:8080/api/urls/gh/stats
```

| Method | Path                   | Description                  | Codes              |
|--------|------------------------|------------------------------|--------------------|
| POST   | `/api/urls`            | Create short link            | 201, 400, 409      |
| GET    | `/{code}`              | Redirect to original URL     | 302, 404, 410      |
| GET    | `/api/urls/{code}/stats` | Link details and click count | 200, 404           |

## Design decisions
- **Random codes + unique constraint** instead of sequential IDs: codes are not guessable; collisions are retried (62^7 ≈ 3.5 trillion combinations).
- **Schema owned by Flyway**; Hibernate only validates it.
- **Cache lives in its own bean** (`UrlLookup`) because `@Cacheable` works via Spring proxies. Expiry is checked after the cache read, so a cached link still expires correctly.
- **Atomic `UPDATE ... SET click_count = click_count + 1`** avoids lost updates under concurrent clicks.

## Possible improvements
- Count clicks asynchronously (queue or batch) instead of one DB write per redirect
- Rate limiting per IP
- Integration tests with Testcontainers
- Click analytics (referrer, country, time series)
- User accounts and per-user link management
