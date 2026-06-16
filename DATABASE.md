# Moneyball Supabase Database Handling

This project is connected to the Supabase `Moneyball` project for future
database-backed features.

## Project

| Setting | Value |
| --- | --- |
| Project name | `Moneyball` |
| Project ref | `skerwftcioihhiotsyjd` |
| API URL | `https://skerwftcioihhiotsyjd.supabase.co` |
| Database host | `db.skerwftcioihhiotsyjd.supabase.co` |
| Region | `ca-central-1` |

Use the checked-in `.mcp.json` for agent access through Supabase MCP. Do not
commit personal access tokens, service role keys, database passwords, or copied
connection strings.

## Runtime Configuration

Local configuration starts from `.env.example`:

```bash
cp .env.example .env
```

The Spring application currently reads only non-secret Supabase identifiers from
environment-backed properties:

```properties
supabase.project-ref=${SUPABASE_PROJECT_REF:skerwftcioihhiotsyjd}
supabase.url=${SUPABASE_URL:https://skerwftcioihhiotsyjd.supabase.co}
supabase.database.host=${SUPABASE_DB_HOST:db.skerwftcioihhiotsyjd.supabase.co}
```

When application code starts using the database directly, add the smallest
needed secret to `.env` or the deployment secret store. Keep frontend-safe
publishable keys separate from server-only credentials. Never expose service
role or secret keys in browser code or public API responses.

## Access Model

Default stance for this backend:

- Spring server code should use server-side credentials only when it needs to
  perform trusted backend work.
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
GraphQL API automatically. If a feature needs direct Supabase API access, verify
the project's Data API settings and grant the required roles intentionally.
Granting API access is separate from RLS; both must be handled.

## Schema Changes

Use migration files for schema changes that belong in this repository. Do not
make untracked dashboard-only schema changes unless the change is explicitly
temporary and will be captured in a migration before merge.

Recommended workflow:

1. Inspect the current Supabase CLI commands with `supabase --help` because CLI
   behavior changes over time.
2. Create a migration with `supabase migration new <descriptive-name>`.
3. Put DDL in the generated migration file.
4. Include RLS, policies, grants, indexes, and comments in the same migration
   when they are part of the same table or feature.
5. Apply and verify the migration in a non-production context first.
6. Run Supabase security and performance advisors after DDL changes.
7. Commit the migration file with the application code that depends on it.

For agent-driven iteration, direct SQL execution through Supabase MCP is
acceptable for exploration only. Once the final shape is known, capture it in a
repo migration before treating it as part of the application.

## Table Design

Use the stable parent tables in application queries:

- `public.game_stats`
- `public.team_game_stats`
- `public.player_game_stats`

These tables are partitioned by `season`. The current physical 2026 partitions
keep the season-prefixed names requested for this project:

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

Use names that describe baseball domain concepts rather than API transport
details. Prefer stable identifiers such as MLB `gamePk`, player IDs, team IDs,
season, and date fields over generated IDs when the upstream entity already has
a durable key.

Guidelines:

- Store raw upstream payloads only when they are needed for replay, auditing, or
  debugging. Otherwise store normalized fields used by the application.
- Keep calculated Moneyball metrics reproducible. If a stored value is derived,
  document the formula version or source code path that produced it.
- Store additive numerators and denominators for metrics that will be aggregated
  over seasons or careers. Recompute rates such as `x_ba`, `x_slg`, `x_woba`,
  strikeout rate, and walk rate from summed components.
- Add unique constraints for natural keys, especially imported MLB entities.
- Add indexes for expected lookup paths before relying on the table in a user
  endpoint.
- Prefer `timestamptz` for timestamps and plain `date` for game dates.

Aggregate views currently exposed for backend use:

- `public.season_team_totals`
- `public.season_player_batting_totals`
- `public.season_player_pitching_totals`
- `public.career_player_batting_totals`
- `public.career_player_pitching_totals`

If these become hot paths after data volume grows, convert them to materialized
views with explicit refresh logic.

## Views And Functions

Views and privileged functions need extra care:

- In Postgres 15 and newer, create exposed views with
  `security_invoker = true` when they should obey caller RLS.
- Keep `security definer` functions out of exposed schemas.
- Treat functions that write data as backend-only unless there is a documented
  RLS and privilege reason to expose them.
- Avoid putting business-critical metric formulas only in SQL if the Kotlin API
  also computes or exposes the same concept. Pick one source of truth.

## Verification Checklist

Before merging database-related work:

- The app still builds with `gradlew.bat build` on Windows or `./gradlew build`
  elsewhere.
- New migrations apply cleanly.
- RLS is enabled on every new table in exposed schemas.
- Policies are tested for allowed and denied users or roles.
- Any Data API exposure uses explicit grants and least privilege.
- Supabase security advisor output has been reviewed.
- Supabase performance advisor output has been reviewed for new tables,
  indexes, policies, and functions.
- No secrets were added to git history.

## References

- Supabase changelog: `https://supabase.com/changelog.md`
- Supabase MCP setup: `https://supabase.com/docs/guides/getting-started/mcp`
- Securing the Data API: `https://supabase.com/docs/guides/api/securing-your-api`
