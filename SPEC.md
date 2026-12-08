# Expense Tracker — Simple Version (spec for Claude Code)

Repo: `C:\Users\sudhi\Documents\Projects\expense-tracker` (Windows, PowerShell).
I am a fresher preparing for a Java interview. Keep everything SIMPLE and EXPLAINABLE.
I know: REST, Spring DI/IoC/beans, Spring Data JPA/Hibernate, Spring Security, JWT.

## Rules
- ONE Spring Boot app (Java 17+, Maven). No microservices, no Kafka, no Kong, no Python, no Redis, no Spring Cloud, no Docker, no external AI/LLM APIs, no Lombok-heavy tricks, no new frameworks.
- Classic layered structure: controller → service → repository → entity, with DTOs.
- Prefer readable code over clever code. Add short comments where logic is not obvious.
- Do NOT install anything on my machine. Use the Maven wrapper (`mvnw`).
- Database: my locally installed MySQL 8 on port 3306. Config from env vars / `.env`.
- No cloud deployment. The project runs locally; GitHub + README + screenshots are the deliverable.
- After each run, give me: (1) files changed, (2) exact commands/steps to test, (3) a table of concepts used that I should be able to explain.

## Step 0 — Save the old version (DONE)
- Tag `microservices-version` pushed (Kafka + 4 services).
- Hardcoded LLM API key and JWT secret replaced with `${...}` placeholders.
- Old folders moved into `legacy/`. New app lives in `backend/`.

---

## RUN 1 — Backend

### Packages (`com.samarpan.expensetracker`)
`controller`, `service`, `repository`, `entity`, `dto`, `security`, `exception`, `config`

### Entities
- `User`: id (Long), username (unique), password (BCrypt), email, fullName, createdAt. Single role "ROLE_USER" (no roles table).
- `RefreshToken`: id, token (UUID string, unique), expiryDate, `@OneToOne User`.
- `Expense`: id, amount (BigDecimal), merchant, category (enum: FOOD, TRAVEL, SHOPPING, BILLS, ENTERTAINMENT, HEALTH, OTHER), currency (default "INR"), expenseDate (LocalDate), note, source (enum MANUAL / SMS), `@ManyToOne User`, createdAt.
- `ddl-auto=update`.

### Security
- `JwtService`: generate/validate HS256 token, secret from `JWT_SECRET` (a long dev default lives in `application.properties`; the env var overrides it), access token 15 min.
- `JwtAuthFilter extends OncePerRequestFilter`: read Bearer token → validate → set SecurityContext. Expired/invalid token → 401 JSON (not 500).
- `SecurityConfig`: stateless, CSRF off, public = `/api/auth/**`, static files (`/`, `/*.html`, `/css/**`, `/js/**`); everything else authenticated.
- Refresh token valid 7 days; on refresh, old token is replaced.

### Endpoints
Auth (public):
- `POST /api/auth/signup` → creates user, returns tokens. Duplicate username → 409.
- `POST /api/auth/login` → `{accessToken, refreshToken, username}`
- `POST /api/auth/refresh` → new access token (+ rotated refresh token)
- `POST /api/auth/logout` → deletes refresh token

User:
- `GET /api/users/me`

Expenses (only the logged-in user's data; user from SecurityContext, never from request body):
- `GET /api/expenses?month=2026-12&category=FOOD` (both optional, sorted newest first)
- `POST /api/expenses`
- `PUT /api/expenses/{id}`
- `DELETE /api/expenses/{id}`
- `GET /api/expenses/summary?month=2026-12` → `{total, byCategory: {FOOD: 1200, ...}}` using a JPQL `GROUP BY` query.
- Accessing another user's expense → 404.

SMS → expense (the "smart" feature, plain Java, no external API):
- `POST /api/expenses/from-sms` body `{ "message": "Rs.450 spent on your card at Swiggy on 08-12-2026" }`
- `SmsParserService` = regex parser:
  - amount: "Rs.450", "Rs 1,200.50", "INR 450", "₹450"
  - merchant: text after "at" / "to" / "on" up to " on <date>" or end
  - date: dd-MM-yyyy or dd/MM/yyyy, else today
  - category: keyword map (swiggy/zomato/dominos → FOOD, uber/ola/irctc → TRAVEL, amazon/flipkart/myntra → SHOPPING, electricity/recharge/airtel/jio → BILLS, netflix/bookmyshow → ENTERTAINMENT, pharmacy/apollo → HEALTH, else OTHER)
  - not a debit/spent message, or no amount found → 422
- Saved with source=SMS, returns the saved expense.

### Validation & errors
- `@Valid` on request DTOs (amount > 0, required fields, etc.).
- One `@RestControllerAdvice` `GlobalExceptionHandler` returning `{timestamp, status, error, message}`.

### Config
- `application.properties` reads: `DB_URL` (default `jdbc:mysql://localhost:3306/expensetracker?createDatabaseIfNotExist=true`), `DB_USERNAME` (default `root`), `DB_PASSWORD`, `JWT_SECRET` (long default), `PORT` (default 8080). Driver `mysql-connector-j`.
- `.env` at repo root (git-ignored) is loaded automatically. `.env.example` contains only `DB_PASSWORD=`.

---

## RUN 2 — Frontend (no Docker)
Plain HTML + CSS + JavaScript (fetch), served by Spring Boot from `src/main/resources/static/`:
- `index.html`: login / signup forms.
- `dashboard.html`: month picker, total spent, category pie chart (Chart.js from CDN), "Paste bank SMS" box, add-expense form, expense table with category filter, edit, delete, logout.
- `js/api.js`: one helper that adds the Bearer token, and on 401 tries refresh once, then logs out.
- Clean, simple CSS. Mobile friendly is enough; no frameworks. Same origin as the API → no CORS.

Done when: `./mvnw spring-boot:run` → full flow works at http://localhost:8080.

---

## RUN 3 — Tests, CI, README
- JUnit 5 + Mockito unit tests (no DB needed): JwtService, AuthService (signup duplicate, login), ExpenseService (create, update other user's → not found, summary), SmsParserService (6–8 sample SMS + non-debit → 422), one `@WebMvcTest` for ExpenseController.
- `.github/workflows/ci.yml` at repo root: `./mvnw -B test` in `backend/`.
- README: what it does, features, tech stack, request flow diagram (mermaid: Browser → JwtAuthFilter → Controller → Service → Repository → MySQL; and the SMS regex flow), API table, how to run locally (set `DB_PASSWORD` in `.env`, `./mvnw spring-boot:run`, open http://localhost:8080), screenshots placeholder, "Earlier version" section linking the `microservices-version` tag (Kafka + 4 services) and why I simplified it.
