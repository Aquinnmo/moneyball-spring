# Repository Architecture & File Responsibility Map

This guide helps AI agents quickly identify which files to read or modify to implement specific changes.

## Core Application

| File / Folder Path | Responsibility |
| --- | --- |
| `src/main/kotlin/ca/adam_montgomery/moneyball/MoneyballApplication.kt` | **Entry Point & Controllers:** Spring Boot initializers, REST endpoints (`GetMapping`), routing logic, and CORS configurations. Starts the `APIInterface`. `@EnableScheduling` for the ingestion daily top-up. |
| `src/main/kotlin/ca/adam_montgomery/moneyball/MLBWrapper.kt` | **Integration & Processing:** Contains `StatsApiWrapper` to fetch basic game data (and season-start-date/date-range schedule lookups), `StatcastWrapper` to fetch advanced metrics + CSV pitch data from Baseball Savant, `SavantLeaderboardWrapper` for season expected-stats leaderboard CSVs (6h in-process cache), and domain assembling logic (`processGame`). |
| `src/main/kotlin/ca/adam_montgomery/moneyball/GameRepository.kt` | **Persistence:** `JdbcTemplate`-based repository upserting every processed game into Postgres (`game`/`team_game`/`batter_game`/`pitcher_game`), plus `existingGamePks`/`gamesForSeason` readers. Also owns the discrete expected-winner rule and `buildExpectedStandings` aggregation. |
| `src/main/kotlin/ca/adam_montgomery/moneyball/IngestionService.kt` | **Ingestion:** Single-threaded, throttled (`INGEST_DELAY_MS`) backfill of missing regular-season finals into Postgres, kicked off at startup and topped up daily via `@Scheduled`. Backs off on 429/403/5xx, aborts a run after 5 consecutive failures (resumable next cycle). |

## Data Models & DTOs
All structured data transfers exist in:
`src/main/kotlin/ca/adam_montgomery/moneyball/structures/`

| File | Responsibility |
| --- | --- |
| `GameData.kt` | DTOs for `StatcastGame`, `Scoreboard`, `GameStats`, etc. parsed from MLB Statcast APIs. |
| `GameStats.kt` | DTOs for `BasicGame`, `LiveData`, `GameDataTeam`, `Player`, etc. mapped from the MLB Stats API. |
| `ProcessedGame.kt` | Our internal merged domain model ready for HTTP response. Advanced heuristics (wOBA, xBA) live here. |
| `Schedule.kt` | DTOs representing the MLB Schedule, plus `SeasonsResponse`/`SeasonInfo` for the season-start-date lookup. |
| `SeasonStats.kt` | DTOs for the season aggregate endpoints: `ExpectedStandings`/`TeamStandingLine` (Postgres-backed) and `SeasonBatterLine`/`SeasonPitcherLine`/`SeasonTeamLine` (Savant-backed). |

## Persistence

Postgres (`postgres:17-alpine` in `docker-compose.yml`, named volume `pgdata`) stores every processed game. Schema in `src/main/resources/schema.sql` (idempotent, run via `spring.sql.init.mode=always`): `game`, `team_game`, `batter_game`, `pitcher_game`, each with typed columns for the common query paths plus a `data JSONB` column holding the full serialized sub-object, so new views are a SQL query away without refetching from MLB/Savant. Uses `spring-boot-starter-jdbc` (not `-data-jdbc`) deliberately — see `DEPLOY.md`/commit history: the Spring Data JDBC starter auto-configures repository/dialect infrastructure that eagerly opens a DB connection at context startup, which this project doesn't need since `GameRepository` is plain `JdbcTemplate`.

## Documentation (AI Context)
- `AI.md` - High-level operational conceptual model (The "what").
- `.instructions.md` - Coding guidelines and guardrails for agents (The "how").
- `API_CONTRACT.md` - The exact structure of available REST API endpoints and data shapes.
- `IMPLEMENTATION_PLAN.md` - Historical roadmap for how the project was structured for AI agents.
