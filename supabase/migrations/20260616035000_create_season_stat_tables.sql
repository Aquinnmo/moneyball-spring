create table if not exists public.game_stats (
    season integer not null check (season between 1876 and 2100),
    game_pk integer not null,
    official_date date,
    scheduled_start_at timestamp with time zone,
    venue_id integer,
    status text not null default '',
    home_team_id integer not null,
    away_team_id integer not null,
    home_runs integer not null default 0 check (home_runs >= 0),
    away_runs integer not null default 0 check (away_runs >= 0),
    home_expected_runs double precision not null default 0,
    away_expected_runs double precision not null default 0,
    home_quality_adjusted_runs double precision not null default 0,
    away_quality_adjusted_runs double precision not null default 0,
    home_expected_win_percentage double precision not null default 0.5 check (home_expected_win_percentage between 0 and 1),
    away_expected_win_percentage double precision not null default 0.5 check (away_expected_win_percentage between 0 and 1),
    home_deserved_run_differential double precision not null default 0,
    away_deserved_run_differential double precision not null default 0,
    is_stolen_game boolean not null default false,
    line_score jsonb not null default '{}'::jsonb,
    shares jsonb not null default '{}'::jsonb,
    differentials jsonb not null default '{}'::jsonb,
    leaders jsonb not null default '{}'::jsonb,
    expected_outcome jsonb not null default '{}'::jsonb,
    source_payload jsonb not null default '{}'::jsonb,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    primary key (season, game_pk),
    check (home_team_id <> away_team_id)
);

create table if not exists public.team_stats (
    season integer not null check (season between 1876 and 2100),
    game_pk integer not null,
    team_id integer not null,
    team_side text not null check (team_side in ('home', 'away')),
    team_name text not null,
    team_abbreviation text not null,
    opponent_team_id integer not null,
    runs integer not null default 0 check (runs >= 0),
    runs_against integer not null default 0 check (runs_against >= 0),
    hits integer not null default 0 check (hits >= 0),
    errors integer not null default 0 check (errors >= 0),
    left_on_base integer not null default 0 check (left_on_base >= 0),
    plate_appearances integer not null default 0 check (plate_appearances >= 0),
    x_ba double precision not null default 0,
    w_oba double precision not null default 0,
    x_slg double precision not null default 0,
    w_ops double precision not null default 0,
    expected_runs_for double precision not null default 0,
    expected_runs_against double precision not null default 0,
    expected_times_on_base double precision not null default 0,
    expected_win_percentage double precision check (expected_win_percentage between 0 and 1),
    expected_win_batting double precision check (expected_win_batting between 0 and 1),
    expected_win_pitching double precision check (expected_win_pitching between 0 and 1),
    scoring_chances integer not null default 0 check (scoring_chances >= 0),
    scoring_chance_conversions integer not null default 0 check (scoring_chance_conversions >= 0),
    scoring_chance_conversion_rate double precision not null default 0 check (scoring_chance_conversion_rate between 0 and 1),
    batting jsonb not null default '{}'::jsonb,
    expected_batting jsonb not null default '{}'::jsonb,
    batted_ball jsonb not null default '{}'::jsonb,
    plate_discipline jsonb not null default '{}'::jsonb,
    pitching jsonb not null default '{}'::jsonb,
    expected_pitching jsonb not null default '{}'::jsonb,
    contact_allowed jsonb not null default '{}'::jsonb,
    expected_outcome jsonb not null default '{}'::jsonb,
    source_payload jsonb not null default '{}'::jsonb,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    primary key (season, game_pk, team_id),
    unique (season, game_pk, team_side),
    foreign key (season, game_pk) references public.game_stats (season, game_pk) on delete cascade,
    check (team_id <> opponent_team_id),
    check (scoring_chance_conversions <= scoring_chances)
);

create table if not exists public.player_stats (
    season integer not null check (season between 1876 and 2100),
    game_pk integer not null,
    player_id integer not null,
    player_role text not null check (player_role in ('batter', 'pitcher')),
    team_id integer not null,
    team_side text not null check (team_side in ('home', 'away')),
    full_name text not null,
    first_name text not null default '',
    last_name text not null default '',
    primary_number text,
    position text,
    bat_hand text,
    pitch_hand text,
    plate_appearances integer not null default 0 check (plate_appearances >= 0),
    at_bats integer not null default 0 check (at_bats >= 0),
    batters_faced integer not null default 0 check (batters_faced >= 0),
    outs integer not null default 0 check (outs >= 0),
    hits integer not null default 0 check (hits >= 0),
    runs integer not null default 0 check (runs >= 0),
    errors integer not null default 0 check (errors >= 0),
    hits_against integer not null default 0 check (hits_against >= 0),
    strikeouts integer not null default 0 check (strikeouts >= 0),
    x_ba double precision not null default 0,
    w_oba double precision not null default 0,
    x_slg double precision not null default 0,
    w_ops double precision not null default 0,
    expected_times_on_base double precision not null default 0,
    expected_bases double precision not null default 0,
    expected_runs_against double precision not null default 0,
    max_exit_velocity double precision not null default 0,
    average_exit_velocity double precision not null default 0,
    average_launch_angle double precision not null default 0,
    average_bat_speed double precision not null default 0,
    max_bat_speed double precision not null default 0,
    risp_plate_appearances integer not null default 0 check (risp_plate_appearances >= 0),
    risp_conversions integer not null default 0 check (risp_conversions >= 0),
    risp_conversion_rate double precision not null default 0 check (risp_conversion_rate between 0 and 1),
    batting jsonb not null default '{}'::jsonb,
    expected_batting jsonb not null default '{}'::jsonb,
    batted_ball jsonb not null default '{}'::jsonb,
    pitching jsonb not null default '{}'::jsonb,
    expected_pitching jsonb not null default '{}'::jsonb,
    contact_allowed jsonb not null default '{}'::jsonb,
    plate_discipline jsonb not null default '{}'::jsonb,
    source_payload jsonb not null default '{}'::jsonb,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    primary key (season, game_pk, player_id, player_role),
    foreign key (season, game_pk) references public.game_stats (season, game_pk) on delete cascade,
    foreign key (season, game_pk, team_id) references public.team_stats (season, game_pk, team_id) on delete cascade,
    check (risp_conversions <= risp_plate_appearances)
);

create index if not exists game_stats_season_official_date_idx
    on public.game_stats (season, official_date);

create index if not exists game_stats_home_team_season_idx
    on public.game_stats (season, home_team_id);

create index if not exists game_stats_away_team_season_idx
    on public.game_stats (season, away_team_id);

create index if not exists team_stats_team_season_idx
    on public.team_stats (team_id, season);

create index if not exists team_stats_game_side_idx
    on public.team_stats (season, game_pk, team_side);

create index if not exists player_stats_player_season_idx
    on public.player_stats (player_id, season);

create index if not exists player_stats_team_season_idx
    on public.player_stats (team_id, season);

create index if not exists player_stats_role_season_idx
    on public.player_stats (player_role, season);

alter table public.game_stats enable row level security;
alter table public.team_stats enable row level security;
alter table public.player_stats enable row level security;

comment on table public.game_stats is
    'Season-scoped processed Moneyball game summaries keyed by MLB gamePk.';
comment on table public.team_stats is
    'Season-scoped per-game team Moneyball stats for home and away teams.';
comment on table public.player_stats is
    'Season-scoped per-game player Moneyball stats for batters and pitchers.';

comment on column public.game_stats.season is
    'MLB season for these stats, such as 2026.';
comment on column public.game_stats.source_payload is
    'Optional ProcessedGame JSON snapshot used for replay/debugging.';
comment on column public.team_stats.source_payload is
    'Optional Team JSON snapshot used for replay/debugging.';
comment on column public.player_stats.source_payload is
    'Optional Batter or Pitcher JSON snapshot used for replay/debugging.';
