# BankFlow — Secure Banking Management REST API

Java 21 / Spring Boot 3.5 backend for customers, INR bank accounts and financial transactions. A learning project with transactional services, database locking, versioned migrations and automated integration tests.

## Features

- JWT registration/login and account ownership authorization.
- Customer CRUD, validation, normalized emails and duplicate detection.
- Savings/current accounts, balance enquiries and zero-balance closure.
- Deposits, withdrawals and transfers with decimal precision, balance limits and overdraft prevention.
- Atomic transfers: balances and journal commit together or roll back together.
- Pessimistic account locks; transfers acquire locks in ascending account ID order.
- Transaction history with unique references, balance snapshots and bounded pagination.
- Request DTOs exclude server-managed fields; consistent validation/conflict/not-found errors.
- MySQL, Flyway, H2 demo/tests, Postman workflow, Docker Compose and GitHub Actions.

## Security

`POST /api/auth/register` creates a customer account and returns a JWT. `POST /api/auth/login` returns a new JWT for an existing customer. All banking endpoints except `/api/health` and `/api/auth/**` require:

```http
Authorization: Bearer <access-token>
```

The API checks account ownership before reading, depositing, withdrawing or closing an account. A customer must own the source account of a transfer; the target can belong to a different customer. Passwords are BCrypt hashes and are never returned in API responses.

For any non-local environment, set a long random `JWT_SECRET` environment variable. The built-in secret is for local development only.

## Quick start without MySQL

Open this directory (containing pom.xml) in PowerShell with JDK 21 installed:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=demo'
```

Check `GET http://localhost:8080/api/health`. Demo mode starts an empty in-memory H2 database; data disappears on shutdown. The health endpoint is liveness only, not a database readiness probe.

## MySQL setup

Create a **new** database and a dedicated application user with privileges on that database. Configure credentials through environment variables:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/bankflow'
$env:DB_USERNAME = 'bankflow'
$env:DB_PASSWORD = 'your-local-password'
.\mvnw.cmd spring-boot:run
```

Flyway creates the schema; Hibernate validates it. Optional `PORT` changes port 8080. Do not commit credentials.

**Existing customer database:** the old project used `ddl-auto=update`. Flyway deliberately refuses to adopt a nonempty schema silently. Back up first. Prefer a new database for the demo. To retain existing customers, verify the table matches `V1__customers.sql`, resolve case-insensitive duplicate emails, then set `SPRING_FLYWAY_BASELINE_ON_MIGRATE=true` and `SPRING_FLYWAY_BASELINE_VERSION=1` for the first startup only. Remove these variables after migration succeeds. Never baseline an unchecked schema.

## Docker

```powershell
Copy-Item .env.example .env
# Edit both passwords in .env, then:
docker compose up --build
```

Starts MySQL 8.4 and the API at localhost:8080. A named volume preserves MySQL data. `docker compose down` stops containers and retains data. Changing .env credentials does not change users in an existing volume. The API port binds to localhost. Docker builds also run the H2 tests.

## Demo workflow

Import `BankFlow.postman_collection.json` into Postman and use **Run collection**. The collection captures generated IDs. It creates two customers/accounts, deposits INR 1000, withdraws INR 100, transfers INR 250 and demonstrates a rejected overdraft. Final balances: INR 650 and INR 250. Each run generates fresh customer emails.

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/health` | Liveness |
| POST, GET | `/api/customers` | Create/list customers |
| GET, PUT, DELETE | `/api/customers/{id}` | Read/update/delete customer |
| POST | `/api/accounts` | Open zero-balance account |
| GET | `/api/accounts/{id}` | Account details |
| GET | `/api/accounts/{id}/balance` | Balance and currency |
| GET | `/api/customers/{id}/accounts` | Paginated accounts |
| POST | `/api/accounts/{id}/deposits` | Deposit |
| POST | `/api/accounts/{id}/withdrawals` | Withdraw |
| POST | `/api/transfers` | Transfer |
| GET | `/api/accounts/{id}/transactions` | Paginated history |
| POST | `/api/accounts/{id}/close` | Close zero-balance account |

See [API examples](docs/API.md), [design notes](docs/ARCHITECTURE.md) and [learning guide](docs/LEARNING.md).

## Verification

```powershell
.\mvnw.cmd clean verify
```

Tests use H2 in MySQL compatibility mode without an external database. They cover HTTP behavior, validation, duplicate emails, account constraints, rollback after simulated journal failure, competing withdrawals and opposite-direction transfers. H2 cannot prove MySQL-specific lock/migration behavior; repeat the workflow against MySQL before claiming that validation. GitHub Actions runs Maven verification on pushes and pull requests.

See [the verification record](docs/VERIFICATION.md) for the completed H2/MySQL checks and remaining platform checks.

## Deployment

The Docker image is ready for a container host. Before deploying, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` and optionally `PORT` as platform secrets/environment variables. See [deployment notes](docs/DEPLOYMENT.md) for a checklist and a Render example.


Framework references: [JPA locking](https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html), [Spring Boot 3.5 database initialization](https://docs.spring.io/spring-boot/3.5/how-to/data-initialization.html).

