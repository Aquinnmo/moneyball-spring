# Moneyball Supabase Database Handling

This project uses the Supabase `Moneyball` project for persistent game, team,
and player stat storage.

## Project

| Setting | Value |
| --- | --- |
| Project name | `Moneyball` |
| Project ref | `skerwftcioihhiotsyjd` |
| API URL | `https://skerwftcioihhiotsyjd.supabase.co` |
| Database host | `db.skerwftcioihhiotsyjd.supabase.co` |
| Region | `ca-central-1` |

Use `.mcp.json` for agent access through Supabase MCP. Do not commit personal
access tokens, service role keys, database passwords, or copied connection
strings.

## Runtime Configuration

Local configuration starts from `.env.example`:

```bash
cp .env.example .env
```

The Spring application reads these Supabase properties from the environment:

```properties
supabase.project-ref=${SUPABASE_PROJECT_REF:skerwftcioihhiotsyjd}
supabase.url=${SUPABASE_URL:https://skerwftcioihhiotsyjd.supabase.co}
supabase.database.host=${SUPABASE_DB_HOST:db.skerwftcioihhiotsyjd.supabase.co}
supabase.database.port=${SUPABASE_DB_PORT:5432}
supabase.database.name=${SUPABASE_DB_NAME:postgres}
supabase.database.user=${SUPABASE_DB_USER:postgres}
supabase.database.password=${SUPABASE_DB_PASSWORD:}
supabase.database.ssl-mode=${SUPABASE_DB_SSL_MODE:require}
supabase.database.url=${SUPABASE_DB_URL:}
```

`POST /game={gamePk}/persist` writes through direct server-side Postgres access
using JDBC. It does not connect to Supabase at application startup. Configure
either:

- `SUPABASE_DB_URL` as a full `jdbc:postgresql://`, `postgresql://`, or
  `postgres://` URL.
- `SUPABASE_DB_HOST` plus `SUPABASE_DB_PASSWORD`, with optional port, database,
  user, and SSL mode overrides.

If `SUPABASE_DB_URL` already contains credentials, do not duplicate them in
other environment variables. Keep frontend-safe publishable keys separate from
server-only credentials, and never expose service role keys, secret keys,
database passwords, or connection strings in browser code or public API
responses.

## Access Model

Default stance for this backend:

- Spring server code performs trusted writes.
- Public clients should call this Spring API, not the Supabase database
  directly, unless a feature explicitly needs Supabase client access.
- Every table in an exposed schema, including `public`, must have Row Level
  Security enabled before `anon` or `authenticated` roles are granted access.
- Policies must match the actual product rule for the table. Do not add broad
  `true` policies as placeholders.
- Do not use user-editable metadata for authorization decisions. If Supabase
  Auth is added later, authorization claims belong in app metadata or durable
  database tables, not user metadata.

Recent Supabase behavior means new tables may not be exposed to the Data API or
GraphQL API automatically. This app writes through direct Postgres JDBC, so the
persist endpoint does not depend on Data API exposure. If a future feature needs
direct Supabase API access, verify the project's Data API settings and grant the
required roles intentionally. Granting API access is separate from RLS; both
must be handled.

## Table Design

Use the stable parent tables in application queries:

- `public.game_stats`
- `public.team_game_stats`
- `public.player_game_stats`

These tables are partitioned by `season`. The physical 2026 partitions keep the
season-prefixed names requested for this project:

- `public."2026_game_stats"` partition of `public.game_stats`
- `public."2026_team_stats"` partition of `public.team_game_stats`
- `public."2026_player_stats"` partition of `public.player_game_stats`

Because the physical partition names start with digits, direct SQL against a
partition must quote them exactly. Prefer querying the parent tables so Postgres
can prune to the right season partition:

```sql
select *
from public.game_stats
where season = 2026
  and game_pk = 123456;
```

Only query a partition directly for maintenance:

```sql
select *
from public."2026_game_stats";
```

The endpoint writes one `game_stats` row, two `team_game_stats` rows, and one
`player_game_stats` row per batter/pitcher role. Team and player rows are
deleted and reinserted for a `(season, game_pk)` before each persist so repeated
calls replace stale detail rows.

Guidelines:

- Store additive numerators and denominators for metrics that will be
  aggregated over seasons or careers.
- Recompute rates such as `x_ba`, `x_slg`, `w_oba`, strikeout rate, and walk
  rate from summed components.
- Keep raw processed payload JSON for replay, auditing, and debugging, but do
  not query JSON fields when a normalized additive column exists.
- Use stable MLB identifiers: `game_pk`, team IDs, player IDs, `season`, and
  `official_date`.
- Prefer `timestamptz` for timestamps and plain `date` for baseball dates.

Aggregate views currently exposed for backend use:

- `public.season_team_totals`
- `public.season_player_batting_totals`
- `public.season_player_pitching_totals`
- `public.career_player_batting_totals`
- `public.career_player_pitching_totals`

If these become hot paths after data volume grows, convert them to materialized
views with explicit refresh logic.

## Schema Changes

Use migration files for schema changes that belong in this repository. Do not
make untracked dashboard-only schema changes unless the change is explicitly
temporary and will be captured in a migration before merge.

Recommended workflow:

1. Inspect current Supabase CLI commands with `supabase --help`.
2. Create a migration with `supabase migration new <descriptive-name>`.
3. Put DDL in the generated migration file.
4. Include RLS, policies, grants, indexes, and comments when they are part of
   the same table or feature.
5. Apply and verify the migration in a non-production context first.
6. Run Supabase security and performance advisors after DDL changes.
7. Commit the migration file with the application code that depends on it.

For agent-driven iteration, direct SQL execution through Supabase MCP is
acceptable for exploration only. Once the final shape is known, capture it in a
repo migration before treating it as part of the application.

## Views And Functions

- In Postgres 15 and newer, create exposed views with
  `security_invoker = true` when they should obey caller RLS.
- Keep `security definer` functions out of exposed schemas.
- Treat functions that write data as backend-only unless there is a documented
  RLS and privilege reason to expose them.
- Avoid putting business-critical metric formulas only in SQL if the Kotlin API
  also computes or exposes the same concept. Pick one source of truth.

## Verification Checklist

Before merging database-related work:

- The app builds with `gradlew.bat build` on Windows or `./gradlew build`
  elsewhere.
- New migrations apply cleanly.
- RLS is enabled on every new table in exposed schemas.
- Policies are tested for allowed and denied users or roles.
- Any Data API exposure uses explicit grants and least privilege.
- Supabase security advisor output has been reviewed.
- Supabase performance advisor output has been reviewed.
- No secrets were added to git history.

## References

- Supabase changelog: `https://supabase.com/changelog.md`
- Supabase MCP setup: `https://supabase.com/docs/guides/getting-started/mcp`
- Securing the Data API: `https://supabase.com/docs/guides/api/securing-your-api`
