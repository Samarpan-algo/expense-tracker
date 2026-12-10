# Expense Tracker: microservices version

The same expense tracker as [`backend/`](../backend), split into four Spring Boot services
that talk over HTTP (through a gateway) and Kafka (events). Everything runs locally with Docker Compose.

> **Honest note:** for an app this size, the single Spring Boot app in `backend/` is the better choice:
> simpler to run, test and debug. This version was built to learn how distributed systems work.

## Architecture

```mermaid
flowchart LR
    Browser -->|":8080 (only published port)"| GW[api-gateway<br/>JWT check + static frontend]
    GW -->|"/api/auth/**, /api/users/**"| AUTH[auth-service]
    GW -->|"/api/expenses/**"| EXP[expense-service]
    GW -->|"/api/budgets/**"| BUD[budget-service]
    AUTH --> ADB[(auth_db)]
    EXP --> EDB[(expense_db)]
    BUD --> BDB[(budget_db)]
    EXP -->|"expense-events<br/>CREATED / UPDATED / DELETED"| K{{Kafka}}
    K --> BUD
```

| Service | What it does |
|---|---|
| `api-gateway` | Serves the frontend. Checks the JWT on every `/api/**` call except `/api/auth/**`. Removes any `X-User-Id` sent by the client and sets it from the token. Routes to the services. |
| `auth-service` | Signup, login, refresh (rotating refresh tokens), logout, `/api/users/me`. BCrypt passwords. JWT with a `userId` claim. |
| `expense-service` | Expense CRUD, filters, monthly summary, SMS parser. After each DB commit it publishes an event to Kafka. |
| `budget-service` | Monthly limits per category. Keeps a local copy of every expense from the Kafka events and sums it. |

One MySQL container holds three databases (one per service). Kafka runs in KRaft mode (no Zookeeper).

## Run

Needs only Docker Desktop. The jars are built inside Docker.

```bash
cd microservices
cp .env.example .env      # then put long random values in .env
docker compose up --build -d
```

Open http://localhost:8080. The first build downloads Maven dependencies and takes a few minutes.

```bash
docker compose ps                     # status / health
docker compose logs -f budget-service # follow one service's logs
docker compose stop                   # stop (data is kept)
docker compose down                   # remove containers (MySQL data volume is kept)
docker compose down -v --rmi local    # remove containers, images and the MySQL volume
```

Unit tests (run inside Docker, one service at a time):

```bash
docker build --target test auth-service
```

## Try the event flow

1. Set a FOOD budget on the dashboard.
2. Add a FOOD expense. About 1 second later the Budgets card shows the new `spent`.
3. `docker compose stop budget-service`, add another expense (it still saves),
   `docker compose start budget-service`: the card catches up, because Kafka kept the event.

## Known limitation

The expense is saved first, and the Kafka event is sent after the commit.
**If Kafka is down at that moment, that event is lost**: the expense exists, but budget-service never counts it.
The saving still succeeds (short producer timeouts), and the error is logged.
The *transactional outbox pattern* would fix this: write the event into an `outbox` table in the same
DB transaction, and let a separate job send it to Kafka later.
