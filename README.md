# Moneyball Spring Boot API

A Spring Boot backend application providing aggregated and advanced baseball statistics by blending MLB's Stats API with Baseball Savant's Statcast data.

## Agent Workflow & Development

If you are an AI assistant working in this repository, follow these workflows to ensure stability and correctness:

### 1. Navigating the Source
- **Do not guess** the file structure. Reference `ARCHITECTURE.md` to find the exact file you need.
- If modifying the API output, always verify and update `API_CONTRACT.md`.
- Read and respect `.instructions.md` for coding conventions (Kotlin & Spring).

### 2. Build & Running
This is a standard Gradle project. Use the provided wrapper commands in your terminal tools:

**To build the project and compile classes:**
```bash
./gradlew build
```

**Local development database (required before running the app):**

The app talks to Postgres on boot — it runs `schema.sql` at startup (`spring.sql.init.mode=always`), so the context fails to start without a database (`Connection to localhost:5432 refused`). Start Docker Desktop, then:
```bash
docker compose -f docker-compose.dev.yml up -d
```
This runs `postgres:17-alpine` on host port `5432` with database/user/password all `moneyball` — the same values `application.properties` falls back to, so no configuration is needed on the app side. (Point somewhere else with `SPRING_DATASOURCE_URL`/`_USERNAME`/`_PASSWORD` if you prefer your own Postgres.) The schema is created automatically on first boot and is idempotent.

Stop it with `docker compose -f docker-compose.dev.yml down`, adding `-v` to wipe the `pgdata-dev` volume for a clean slate.

**To start the local development server (runs on `http://localhost:8080/`):**
```bash
INGEST_ENABLED=false ./gradlew bootRun
```
`INGEST_ENABLED=false` matters locally: `IngestionService` defaults to enabled and kicks off a full-season backfill on startup (~5.5 hours of throttled MLB/Savant calls). Set the same environment variable in your IntelliJ run configuration. Leave it unset only when you actually want your local database populated.

### 2.1 Docker Deployment

Build the container image from the repository root:
```bash
docker build -t moneyball-spring:latest .
```
The Docker build compiles the Spring Boot JAR inside the image build (no pre-built `build/libs` directory required).

Run the REST API as a containerized server on port `8080`:
```bash
docker run --rm -p 8080:8080 moneyball-spring:latest
```

### 3. Testing
Before proposing a final code change to the user, ensure it compiles and tests currently pass:
```bash
./gradlew test
```

*Note on Windows:* Use `gradlew.bat` instead of `./gradlew`.

## Overview
This system serves a frontend client (expected at `http://localhost:5173` or `https://adam-montgomery.ca`) by processing raw, pitch-by-pitch data and calculating in-game metrics like expected Batting Average (xBA), weighted On-Base Average (wOBA), expected runs created, quality-adjusted deserved runs, batted-ball quality, plate discipline, expected-vs-actual deltas, game shares, and per-game leaders.

The `/game={gamePk}` response is intentionally frontend-ready. It includes grouped stat blocks for teams, batters, pitchers, and a game summary so clients can render box-score views, MoneyPuck-style share charts, leaderboards, expected outcome panels, and advanced stat tables without recalculating denominators. Expected win percentages are driven by deserved runs, blending expected offensive production with opposing pitching prevention.

See `AI.md` for a comprehensive breakdown of how this pipeline operates.
