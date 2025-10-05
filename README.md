# EnumDay Task — Auth & Talent Profile (minimal)

## What is in this repo
- `src/` — Java Spring Boot source
- `tests/` — unit + integration tests
- `docs/openapi.yaml` — OpenAPI spec
- `postman/EnumDayTask.postman_collection.json` — Postman collection (optional)
- `README.md` — this document

---

## Quick start (Windows / Linux / macOS)

Requirements: JDK 17, Maven 3.8+

```bash
# build + tests
mvn clean verify

# run the app
mvn spring-boot:run
# OR
java -jar target/<your-artifact>.jar

```

## Task → subtask breakdown
### Auth (summary)
POST /v1/auth/signup — accept email, password. Creates TalentUser with PENDING status and returns a verification token (we return token in response for this task instead of sending email).

POST /v1/auth/verify-email — requires Authorization: Bearer <token> and body containing email. Marks user VERIFIED, token is single-use and expires.

POST /v1/auth/login — accept email, password. Validates credentials and VERIFIED status, creates AuthSession and a RefreshToken (returns accessToken (sessionId) + refreshToken).

POST /v1/auth/refresh-token — accept refreshToken (JSON body or Authorization header). Validates and rotates refresh token (single-use): revoke the presented token, issue new accessToken and refreshToken.

POST /v1/auth/logout — accept Authorization: Bearer <accessToken> or JSON body { "sessionId": "<id>" }. Revokes session and associated refresh tokens.

GET /v1/profile/me — authenticated endpoint. Returns profile fields, completeness (0/50/100) and missing array.

POST /v1/profile/me — authenticated. Upsert profile (partial updates allowed). Fields: statementOfPurpose, transcript. No duplicate profiles; update replaces fields.

GET /.well-known/health — unauthenticated readiness/liveness check. Returns {"status":"ok"} when critical dependencies are reachable.
## API docs URL + sample cURLs

### API docs (interactive)
When the app runs locally the interactive API docs (Swagger UI) are available at:

Swagger UI: http://localhost:8080/swagger-ui.html (or /swagger-ui/index.html)

Raw OpenAPI: http://localhost:8080/v3/api-docs

Local copy: docs/openapi.yaml

If the UI does not appear, ensure `springdoc-openapi-starter-webmvc-ui` is on the classpath and the app is running.

---

### Example cURL commands (replace `localhost:8080` if running elsewhere)

#### Signup (returns verification token)
```bash
curl -X POST "http://localhost:8080/v1/auth/signup" \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"Passw0rd!"}'
```
##### Response Example
{"message":"Registration successful. Use the returned token to verify email. ","token":"<token>"}

#### Verify Email (token in Authorization header, email in body)
```bash
curl -X POST "http://localhost:8080/v1/auth/verify-email" \
-H "Content-Type: application/json" \
-H "Authorization: Bearer <token>" \
-d '{"email":"alice@example.com"}'
```

#### Login (returns accessToken + refreshToken)
```bash
curl -X POST "http://localhost:8080/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"Passw0rd!"}'
```
##### Response Example
{
"message": "Login successful,"
"accessToken": "<accessToken>",
"refreshToken": "<refreshToken>"
}

#### Refresh (rotate refresh token)
```bash
curl -X POST "http://localhost:8080/v1/auth/refresh" \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<refreshToken>"}'

````
##### Response Example
{
"message": "Token refreshed",
"accessToken": "<newAccessToken>",
"refreshToken": "<newRefreshToken>"
}


#### Logout (revoke session)
```bash
curl -X POST "http://localhost:8080/v1/auth/logout" \
  -H "Authorization: Bearer <accessToken>"
  #OR
curl -X POST "http://localhost:8080/v1/auth/logout" \
  -H "Content-Type: application/json" \
  -d '{"sessionId":"<accessToken>"}'
  
```
### Response
204 No Content

#### Profile endpoints
##### View profile (authenticated)
```bash
curl -H "Authorization: Bearer <accessToken>" \
    http://localhost:8080/v1/profile/me
```
### Response (example)
{
"id":"<profileUuid or null>",
"userId":"<userUuid>",
"statementOfPurpose":"I want to join ...",
"transcript":"transcript.pdf",
"completeness":100,
"missing":[],
"createdAt":"2025-10-05T12:00:00Z",
"updatedAt":"2025-10-05T12:00:00Z"
}

### Update / create profile (authenticated)
```bash
curl -X POST "http://localhost:8080/v1/profile/me" \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{"statementOfPurpose":"My SOP ...","transcript":"uploaded.pdf"}'
```
### Health
```bash
curl http://localhost:8080/.well-known/health
```

### Response (healthy)
```bash
{ "status":"ok" }
```

### How to run tests & view coverage
Unit tests use JUnit 5 and Mockito; integration tests run with Spring Boot (H2). Jacoco is used for coverage reporting.
```bash
mvn test
# or full build + tests
mvn clean verify

mvn jacoco:report

```
### Postman & OpenAPI
- Postman collection: postman/EnumDayTask.postman_collection.json — import into Postman to test the endpoints quickly.

- OpenAPI spec: docs/openapi.yaml — you can generate/update it from controllers (springdoc) or use it to import to tools.

### Any assumptions / trade-offs (read before reviewing code)
- Opaque access tokens: accessToken is an opaque UUID (stored as sessionId in DB).
- Single-use refresh token rotation: implemented (presented token revoked on use and a new refresh token issued). This reduces replay risk.
- Rate-limiting: simple in-memory attempt tracker (ConcurrentHashMap).
- Security: endpoints needed for auth and documentation are permitted in SecurityConfig; all other endpoints are authenticated. Make sure the SessionAuthenticationFilter (or equivalent) is configured to turn Authorization: Bearer <accessToken> into a Spring Authentication.

