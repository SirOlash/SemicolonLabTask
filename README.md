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
- [x] signup — accept `email`, `password` (creates user `PENDING`, returns token)
- [x] verifyEmail — accept `email` + token (marks user `VERIFIED`, single-use token)
- [x] login — validate credentials, create `AuthSession` (returns `sessionToken`)
- [x] logout — revoke session (`revoked = true`)


## API docs URL + sample cURLs

### API docs (interactive)
When the app runs locally the interactive API docs (Swagger UI) are available at:

- Swagger UI: `http://localhost:8080/swagger-ui.html` (or `/swagger-ui/index.html`)
- Raw OpenAPI JSON: `http://localhost:8080/v3/api-docs`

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

#### Login (returns sessionToken)
```bash
curl -X POST "http://localhost:8080/v1/auth/login" \
-H "Content-Type: application/json" \
-d '{"email":"alice@example.com","password":"Passw0rd!"}'
```
##### Response Example
{"message":"Login successful","sessionId":"<sessionToken>"}


#### Logout (revoke session)
```bash
curl -X POST "http://localhost:8080/v1/auth/logout" \
  -H "Authorization: Bearer <session-id>"
```