# Expense Tracker — Simple Version (spec for Claude Code)

Repo: `C:\Users\sudhi\Documents\Projects\expense-tracker` (Windows, PowerShell).
I am a fresher preparing for a Java interview. Keep everything SIMPLE and EXPLAINABLE.
I know: REST, Spring DI/IoC/beans, Spring Data JPA/Hibernate, Spring Security, JWT.

## Rules
- ONE Spring Boot app (Java 17+, Maven). No microservices, no Kafka, no Kong, no Python, no Redis, no Spring Cloud, no Lombok-heavy tricks, no new frameworks.
- Classic layered structure: controller → service → repository → entity, with DTOs.
- Prefer readable code over clever code. Add short comments where logic is not obvious.
- Do NOT install anything on my machine (no Maven, no DB). Use the Maven wrapper (`mvnw`). If you download a tool, remove it after.
- Database: MySQL 8, run as a Docker container from `docker-compose.yml` (no MySQL install on my machine). Config from env vars.
- No cloud deployment. The project runs locally; GitHub + README + screenshots are the deliverable.
- Work in the 3 runs below. After each run, STOP and give me: (1) files changed, (2) exact commands/Postman steps to test, (3) a table of concepts used that I should be able to explain.

## Step 0 — Save the old version
- Commit everything, create git tag `microservices-version`, push the tag.
- Search the whole repo (including the old folders) for the hardcoded LLM API key (`OPENAI_API_KEY` in `infra/services.yml`) and the hardcoded JWT secret, and replace them with `${...}` placeholders. Do not print the key's value in your output. (I revoke the old key myself in the Mistral console.)
- Move the old folders (authservice, userservice, expenseservice, dsservice, infra) into `legacy/`. Build the new app in `backend/`, reusing my authservice JWT code where it fits.

---

## RUN 1 — Backend

### Packages (`com.samarpan.expensetracker`)
`controller`, `service`, `repository`, `entity`, `dto`, `security`, `exception`, `config`

### Entities
- `User`: id (Long), username (unique), password (BCrypt), email, fullName, createdAt. Single role "ROLE_USER" (no roles table).
- `RefreshToken`: id, token (UUID string, unique), expiryDate, `@OneToOne User`.
- `Expense`: id, amount (BigDecimal), merchant, category (enum: FOOD, TRAVEL, SHOPPING, BILLS, ENTERTAINMENT, HEALTH, OTHER), currency (default "INR"), expenseDate (LocalDate), note, source (enum MANUAL / SMS), `@ManyToOne User`, createdAt.
- `ddl-auto=update`.

### Security (reuse my JWT knowledge)
- `JwtService`: generate/validate HS256 token, secret from env `JWT_SECRET`, access token 15 min.
- `JwtAuthFilter extends OncePerRequestFilter`: read Bearer token → validate → set SecurityContext. Expired/invalid token → 401 JSON (not 500).
- `SecurityConfig`: stateless, CSRF off, public = `/api/auth/**`, static files (`/`, `/*.html`, `/css/**`, `/js/**`); everything else authenticated.
- Refresh token valid 7 days; on refresh, old token is replaced.

### Endpoints
Auth (public):
- `POST /api/auth/signup` → creates user, returns tokens. Duplicate username → 409.
- `POST /api/auth/login` → `{accessToken, refreshToken, username}`
- `POST /api/auth/refresh` → new access token
- `POST /api/auth/logout` → deletes refresh token

User:
- `GET /api/users/me`

Expenses (only the logged-in user's data; get user from SecurityContext, never from request body):
- `GET /api/expenses?month=2026-12&category=FOOD` (both optional, sorted newest first)
- `POST /api/expenses`
- `PUT /api/expenses/{id}`
- `DELETE /api/expenses/{id}`
- `GET /api/expenses/summary?month=2026-12` → `{total, byCategory: {FOOD: 1200, ...}}` using a JPQL `GROUP BY` query.
- Accessing another user's expense → 404.

SMS → expense (the "smart" feature):
- `POST /api/expenses/from-sms` body `{ "message": "Rs.450 spent on your card at Swiggy on 08-12-2026" }`
- `SmsParserService`: uses Spring `RestClient` to call the Mistral chat completions API (`MISTRAL_API_KEY` env var, model `mistral-small-latest`, JSON response format). Prompt asks for `{amount, merchant, category, date}` only.
- Parse JSON with Jackson into a DTO, clean the amount (remove ₹, Rs, commas), validate, save with source=SMS, return the saved expense.
- If the message isn't a transaction or parsing fails → 422 with a clear message. If Mistral is down → 503.

### Validation & errors
- `@Valid` on request DTOs (amount > 0, required fields, etc.).
- One `@RestControllerAdvice` `GlobalExceptionHandler` returning `{timestamp, status, error, message}`.

### Config
- `application.properties` reads: `DB_URL` (default `jdbc:mysql://localhost:3306/expensetracker`), `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `MISTRAL_API_KEY`, `PORT` (default 8080). Use the `mysql-connector-j` driver.
- `docker-compose.yml` at repo root with a `mysql:8` service (port 3306, named volume so data survives restarts, healthcheck, database `expensetracker` created automatically). In Run 1 I only start MySQL with `docker compose up -d mysql` and run the app with `./mvnw spring-boot:run`.
- `.env.example` at repo root with placeholders. `.env` in `.gitignore`. No secrets in code.

Done when: all endpoints work in Postman. Give me a Postman test sequence (signup → login → add → list → summary → from-sms → update → delete → refresh).

---

## RUN 2 — Frontend + Docker
### Frontend: plain HTML + CSS + JavaScript (fetch), served by Spring Boot from `src/main/resources/static/`
- `index.html`: login / signup forms.
- `dashboard.html`: month picker, total spent, category pie chart (Chart.js from CDN), "Paste bank SMS" box, add-expense form, expense table with category filter, edit, delete, logout.
- `js/api.js`: one helper that adds the Bearer token, and on 401 tries refresh once, then logs out.
- Clean, simple CSS. Mobile friendly is enough; no frameworks.
(Same origin as the API → no CORS setup needed.)

### Docker
- One multi-stage `backend/Dockerfile` (Maven build stage → JRE run stage).
- Add an `app` service to `docker-compose.yml` that builds `backend/`, reads `.env`, and waits for MySQL to be healthy (`depends_on: condition: service_healthy`).

Done when: `docker compose up --build` → full flow works at http://localhost:8080 (anyone who clones the repo can run the whole project with this one command).

---

## RUN 3 — Tests, CI, README
- JUnit 5 + Mockito unit tests (no DB needed): JwtService, AuthService (signup duplicate, login), ExpenseService (create, update other user's → not found, summary), SmsParserService (amount cleaning, bad LLM JSON → exception), one `@WebMvcTest` for ExpenseController. ~12–15 tests.
- `.github/workflows/ci.yml` at repo root: `./mvnw -B test` in `backend/`.
- README: what it does, features, tech stack, request flow diagram (mermaid: Browser → JwtAuthFilter → Controller → Service → Repository → MySQL; and SMS flow → Mistral API), API table, how to run locally (`docker compose up --build`), screenshots placeholder, "Earlier version" section linking the `microservices-version` tag (Kafka + 4 services) and why I simplified it.
