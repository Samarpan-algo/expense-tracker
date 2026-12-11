# Expense Tracker

A personal expense tracker built with **Spring Boot**. Users sign up, log in with JWT, record their expenses, and see a monthly breakdown by category. Paste a bank SMS such as *"Rs.450 spent on your card at Swiggy on 08-12-2026"* and the app reads the amount, merchant, category and date for you.

This repo has two versions of the same app:

- **[`backend/`](backend/)**: one Spring Boot application, one MySQL database, and a plain HTML/CSS/JavaScript frontend served by the same app. The rest of this README describes this version.
- **[`microservices/`](microservices/)**: the same app split into a gateway, auth, expense and budget services that talk over Kafka, run with Docker Compose. See [microservices/README.md](microservices/README.md).

## Which version and why

The single app is the right fit for an app this size: one deployable, one database, simple to run and test. The microservices version was built to learn distributed systems. It shows one service going down while the rest of the app keeps working: stop the budget service and expenses still load, with only the Budgets card showing an error.

## Features

- **Sign up / log in** with a BCrypt-hashed password, a JWT access token (15 min) and a refresh token (7 days, rotated on every refresh, revoked on logout)
- **Expenses CRUD**: each user sees and changes only their own expenses
- **Filter** by month and category, newest first
- **Monthly summary**: total spent plus a per-category breakdown, computed in the database with a JPQL `GROUP BY`
- **Add from bank SMS**: a regex parser extracts amount, merchant, date and category
- **Validation and clean errors**: every error has the same JSON shape `{timestamp, status, error, message}`
- **Dashboard**: month picker, total, pie chart, SMS box, add/edit form, table with a category filter

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.5 (Web, Data JPA, Security, Validation) |
| Auth | Spring Security, JWT (jjwt, HS256), BCrypt |
| Database | MySQL 8, Hibernate |
| Frontend | HTML, CSS, JavaScript (`fetch`), Chart.js |
| Build / tests | Maven wrapper, JUnit 5, Mockito, MockMvc |
| CI | GitHub Actions |

## How a request flows

```mermaid
flowchart LR
    B[Browser<br/>dashboard.html + api.js] -->|"HTTP + Bearer JWT"| F[JwtAuthFilter]
    F -->|"valid token: user put in SecurityContext"| C[Controller]
    F -.->|"missing / expired token"| E[401 JSON]
    C -->|DTO| S[Service]
    S --> R[Repository<br/>Spring Data JPA]
    R --> D[(MySQL)]
```

The SMS feature is plain Java. No external API is called:

```mermaid
flowchart LR
    A["POST /api/expenses/from-sms<br/>{message}"] --> P[SmsParserService]
    P --> K{"debit word?<br/>spent / debited / paid..."}
    K -->|no| X[422 Unprocessable Entity]
    K -->|yes| M["Regex: amount (Rs / INR / ₹)<br/>merchant (after at / to / on)<br/>date (dd-MM-yyyy or dd/MM/yyyy)<br/>category (keyword map)"]
    M -->|no amount| X
    M --> S[ExpenseService.create<br/>source = SMS]
    S --> D[(MySQL)]
```

## API

`/api/auth/**` is public. Every other endpoint needs `Authorization: Bearer <accessToken>`.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/signup` | Create an account and return tokens (duplicate username → 409) |
| POST | `/api/auth/login` | `{username, password}` → `{accessToken, refreshToken, username}` |
| POST | `/api/auth/refresh` | `{refreshToken}` → new access token and a new (rotated) refresh token |
| POST | `/api/auth/logout` | `{refreshToken}` → deletes the refresh token |
| GET | `/api/users/me` | Current user's profile |
| GET | `/api/expenses?month=2026-12&category=FOOD` | List expenses (both filters optional) |
| POST | `/api/expenses` | Add an expense |
| PUT | `/api/expenses/{id}` | Update an expense (another user's → 404) |
| DELETE | `/api/expenses/{id}` | Delete an expense (another user's → 404) |
| GET | `/api/expenses/summary?month=2026-12` | `{month, total, byCategory}` |
| POST | `/api/expenses/from-sms` | `{message}` → parsed and saved expense (not a debit SMS → 422) |

## Run it locally

You need Java 17+ and a local MySQL 8 server on port 3306. The database `expensetracker` is created automatically.

1. Copy `.env.example` to `.env` in the repo root and set your MySQL root password: `DB_PASSWORD=...`
2. Start the app:
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
3. Open http://localhost:8080 and sign up.

Optional environment variables: `DB_URL`, `DB_USERNAME` (default `root`), `JWT_SECRET` (overrides the dev default; use at least 32 characters), `PORT` (default `8080`).

Run the tests (no database needed):

```bash
cd backend
./mvnw test
```

## Project structure

```
backend/src/main/java/com/samarpan/expensetracker/
├── controller/   REST endpoints (Auth, User, Expense)
├── service/      business logic, SMS regex parser
├── repository/   Spring Data JPA interfaces, JPQL queries
├── entity/       User, RefreshToken, Expense, enums
├── dto/          request/response records with validation
├── security/     JwtService, JwtAuthFilter, UserDetailsService, 401 entry point
├── exception/    custom exceptions + GlobalExceptionHandler
└── config/       SecurityConfig
backend/src/main/resources/static/   index.html, dashboard.html, css/, js/
```

## Screenshots

_Coming soon: login page, dashboard, SMS import._

## Earlier version

The `legacy/` folder holds the first attempt at this project: auth, user, expense and a Python data-science service behind a **Kong** gateway, with an LLM used to parse SMS. It is kept for reference only and is not maintained; it is also preserved at the [`microservices-version`](https://github.com/Samarpan-algo/expense-tracker/tree/microservices-version) tag. Both current versions replace it, and both parse SMS with a regex parser instead of an LLM call: free, fast, offline and unit-tested.
