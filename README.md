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

**To start the local development server (runs on `http://localhost:8080/`):**
```bash
./gradlew bootRun
```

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

### 2.2 Supabase Setup

This repository is scoped to the Supabase `Moneyball` project:

- Project ref: `skerwftcioihhiotsyjd`
- API URL: `https://skerwftcioihhiotsyjd.supabase.co`
- Database host: `db.skerwftcioihhiotsyjd.supabase.co`

The project includes `.mcp.json` for Supabase MCP access. Authenticate the
Supabase connector in your agent, then reload the session before using Supabase
tools.

For local runtime configuration, start from the checked-in template:

```bash
cp .env.example .env
```

Fill `.env` with local-only keys or database credentials when application code
actually needs Supabase. Do not commit `.env` or real Supabase secrets.

The persistence endpoint `POST /game={gamePk}/persist` requires either
`SUPABASE_DB_URL` or `SUPABASE_DB_HOST` plus `SUPABASE_DB_PASSWORD`. The app
uses these only when that endpoint is called, so local read-only development can
still run without database credentials.

Database handling rules live in `DATABASE.md`. Read that file before adding
schema migrations, RLS policies, database credentials, or direct Supabase API
usage.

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
