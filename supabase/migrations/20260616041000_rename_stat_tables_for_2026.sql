alter table if exists public.game_stats rename to "2026_game_stats";
alter table if exists public.team_stats rename to "2026_team_stats";
alter table if exists public.player_stats rename to "2026_player_stats";

create index if not exists "2026_player_stats_game_team_fk_idx"
    on public."2026_player_stats" (season, game_pk, team_id);
