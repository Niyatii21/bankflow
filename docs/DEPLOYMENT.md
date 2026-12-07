# Deployment checklist

BankFlow is packaged as a Docker image and can run on any container platform with a MySQL-compatible database.

## Required environment variables

| Variable | Example | Notes |
|---|---|---|
| `DB_URL` | `jdbc:mysql://host:3306/bankflow` | JDBC connection URL |
| `DB_USERNAME` | `bankflow` | Application database user |
| `DB_PASSWORD` | secret | Store as a platform secret |
| `JWT_SECRET` | long random string | Use at least 32 bytes; never commit it |
| `PORT` | `8080` | Optional; some hosts inject this automatically |

## Before deployment

1. Create a dedicated empty MySQL database and a least-privileged database user.
2. Set all required values in the host's secret/environment-variable settings.
3. Generate a strong secret; for example, `openssl rand -base64 48`.
4. Do not expose MySQL publicly. Allow access only from the API service.
5. Deploy from the GitHub repository using the included `Dockerfile`.
6. Verify `GET /api/health`, register a sample user, log in, and make an authenticated API call.

## Render example

1. Push the repository to GitHub.
2. In Render, create a new **Web Service** from the repository and select **Docker** as the runtime.
3. Attach a MySQL service/provider and set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
4. Add a random `JWT_SECRET` as a secret and set `PORT` if required by the host.
5. Deploy, then call `/api/health` to confirm the service starts.

The free tiers of many providers sleep or remove idle services. Use only sample data; this is a portfolio application, not production banking infrastructure.
