alter table if exists public."2026_player_stats" rename to "_old_2026_player_stats";
alter table if exists public."2026_team_stats" rename to "_old_2026_team_stats";
alter table if exists public."2026_game_stats" rename to "_old_2026_game_stats";

create table public.game_stats (
    like public."_old_2026_game_stats" including defaults including constraints
) partition by list (season);

create table public.team_game_stats (
    like public."_old_2026_team_stats" including defaults including constraints
) partition by list (season);

create table public.player_game_stats (
    like public."_old_2026_player_stats" including defaults including constraints
) partition by list (season);

drop table if exists public."_old_2026_player_stats";
drop table if exists public."_old_2026_team_stats";
drop table if exists public."_old_2026_game_stats";

alter table public.game_stats
    add primary key (season, game_pk),
    add column home_hits integer not null default 0 check (home_hits >= 0),
    add column away_hits integer not null default 0 check (away_hits >= 0),
    add column home_errors integer not null default 0 check (home_errors >= 0),
    add column away_errors integer not null default 0 check (away_errors >= 0),
    add column home_left_on_base integer not null default 0 check (home_left_on_base >= 0),
    add column away_left_on_base integer not null default 0 check (away_left_on_base >= 0);

alter table public.team_game_stats
    add primary key (season, game_pk, team_id),
    add unique (season, game_pk, team_side),
    add foreign key (season, game_pk) references public.game_stats (season, game_pk) on delete cascade,
    add column official_date date,
    add column scheduled_start_at timestamp with time zone,
    add column at_bats integer not null default 0 check (at_bats >= 0),
    add column singles integer not null default 0 check (singles >= 0),
    add column doubles integer not null default 0 check (doubles >= 0),
    add column triples integer not null default 0 check (triples >= 0),
    add column home_runs integer not null default 0 check (home_runs >= 0),
    add column walks integer not null default 0 check (walks >= 0),
    add column hit_by_pitch integer not null default 0 check (hit_by_pitch >= 0),
    add column strikeouts integer not null default 0 check (strikeouts >= 0),
    add column sac_flies integer not null default 0 check (sac_flies >= 0),
    add column total_bases integer not null default 0 check (total_bases >= 0),
    add column x_hits double precision not null default 0,
    add column x_total_bases double precision not null default 0,
    add column x_weighted_times_on_base double precision not null default 0,
    add column x_woba_denominator integer not null default 0 check (x_woba_denominator >= 0),
    add column x_runs_created double precision not null default 0,
    add column x_linear_weight_runs double precision not null default 0,
    add column quality_adjusted_runs_for double precision not null default 0,
    add column contact_run_value double precision not null default 0,
    add column discipline_run_value double precision not null default 0,
    add column x_home_runs double precision not null default 0,
    add column balls_in_play integer not null default 0 check (balls_in_play >= 0),
    add column hard_hit_balls integer not null default 0 check (hard_hit_balls >= 0),
    add column barrels integer not null default 0 check (barrels >= 0),
    add column sweet_spot_balls integer not null default 0 check (sweet_spot_balls >= 0),
    add column exit_velocity_sum double precision not null default 0,
    add column exit_velocity_samples integer not null default 0 check (exit_velocity_samples >= 0),
    add column max_exit_velocity double precision not null default 0,
    add column launch_angle_sum double precision not null default 0,
    add column launch_angle_samples integer not null default 0 check (launch_angle_samples >= 0),
    add column batters_faced integer not null default 0 check (batters_faced >= 0),
    add column outs integer not null default 0 check (outs >= 0),
    add column pitches_thrown integer not null default 0 check (pitches_thrown >= 0),
    add column strikes_thrown integer not null default 0 check (strikes_thrown >= 0),
    add column balls_thrown integer not null default 0 check (balls_thrown >= 0),
    add column hits_allowed integer not null default 0 check (hits_allowed >= 0),
    add column walks_allowed integer not null default 0 check (walks_allowed >= 0),
    add column hit_by_pitch_allowed integer not null default 0 check (hit_by_pitch_allowed >= 0),
    add column strikeouts_pitched integer not null default 0 check (strikeouts_pitched >= 0),
    add column home_runs_allowed integer not null default 0 check (home_runs_allowed >= 0),
    add column x_hits_allowed double precision not null default 0,
    add column x_total_bases_allowed double precision not null default 0,
    add column x_weighted_times_on_base_allowed double precision not null default 0,
    add column x_at_bats_allowed integer not null default 0 check (x_at_bats_allowed >= 0),
    add column x_woba_denominator_allowed integer not null default 0 check (x_woba_denominator_allowed >= 0),
    add column expected_runs_allowed double precision not null default 0,
    add column quality_adjusted_runs_allowed double precision not null default 0,
    add column x_home_runs_allowed double precision not null default 0,
    add column contact_run_value_allowed double precision not null default 0,
    add column discipline_run_value_allowed double precision not null default 0,
    add column run_prevention_value double precision not null default 0;

alter table public.player_game_stats
    add primary key (season, game_pk, player_id, player_role),
    add foreign key (season, game_pk) references public.game_stats (season, game_pk) on delete cascade,
    add foreign key (season, game_pk, team_id) references public.team_game_stats (season, game_pk, team_id) on delete cascade,
    add column official_date date,
    add column scheduled_start_at timestamp with time zone,
    add column singles integer not null default 0 check (singles >= 0),
    add column doubles integer not null default 0 check (doubles >= 0),
    add column triples integer not null default 0 check (triples >= 0),
    add column home_runs integer not null default 0 check (home_runs >= 0),
    add column walks integer not null default 0 check (walks >= 0),
    add column hit_by_pitch integer not null default 0 check (hit_by_pitch >= 0),
    add column sac_flies integer not null default 0 check (sac_flies >= 0),
    add column total_bases integer not null default 0 check (total_bases >= 0),
    add column walks_allowed integer not null default 0 check (walks_allowed >= 0),
    add column hit_by_pitch_allowed integer not null default 0 check (hit_by_pitch_allowed >= 0),
    add column home_runs_allowed integer not null default 0 check (home_runs_allowed >= 0),
    add column x_hits double precision not null default 0,
    add column x_total_bases double precision not null default 0,
    add column x_weighted_times_on_base double precision not null default 0,
    add column x_woba_denominator integer not null default 0 check (x_woba_denominator >= 0),
    add column x_runs_created double precision not null default 0,
    add column x_linear_weight_runs double precision not null default 0,
    add column quality_adjusted_runs_for double precision not null default 0,
    add column contact_run_value double precision not null default 0,
    add column discipline_run_value double precision not null default 0,
    add column x_home_runs double precision not null default 0,
    add column x_hits_allowed double precision not null default 0,
    add column x_total_bases_allowed double precision not null default 0,
    add column x_weighted_times_on_base_allowed double precision not null default 0,
    add column x_at_bats_allowed integer not null default 0 check (x_at_bats_allowed >= 0),
    add column x_woba_denominator_allowed integer not null default 0 check (x_woba_denominator_allowed >= 0),
    add column quality_adjusted_runs_allowed double precision not null default 0,
    add column x_home_runs_allowed double precision not null default 0,
    add column contact_run_value_allowed double precision not null default 0,
    add column discipline_run_value_allowed double precision not null default 0,
    add column run_prevention_value double precision not null default 0,
    add column balls_in_play integer not null default 0 check (balls_in_play >= 0),
    add column hard_hit_balls integer not null default 0 check (hard_hit_balls >= 0),
    add column barrels integer not null default 0 check (barrels >= 0),
    add column sweet_spot_balls integer not null default 0 check (sweet_spot_balls >= 0),
    add column exit_velocity_sum double precision not null default 0,
    add column exit_velocity_samples integer not null default 0 check (exit_velocity_samples >= 0),
    add column launch_angle_sum double precision not null default 0,
    add column launch_angle_samples integer not null default 0 check (launch_angle_samples >= 0),
    add column balls_in_play_allowed integer not null default 0 check (balls_in_play_allowed >= 0),
    add column hard_hit_balls_allowed integer not null default 0 check (hard_hit_balls_allowed >= 0),
    add column barrels_allowed integer not null default 0 check (barrels_allowed >= 0),
    add column sweet_spot_balls_allowed integer not null default 0 check (sweet_spot_balls_allowed >= 0),
    add column exit_velocity_sum_allowed double precision not null default 0,
    add column exit_velocity_samples_allowed integer not null default 0 check (exit_velocity_samples_allowed >= 0),
    add column launch_angle_sum_allowed double precision not null default 0,
    add column launch_angle_samples_allowed integer not null default 0 check (launch_angle_samples_allowed >= 0),
    add column plate_discipline_pitches integer not null default 0 check (plate_discipline_pitches >= 0),
    add column plate_discipline_strikes integer not null default 0 check (plate_discipline_strikes >= 0),
    add column plate_discipline_balls integer not null default 0 check (plate_discipline_balls >= 0),
    add column plate_discipline_swings integer not null default 0 check (plate_discipline_swings >= 0),
    add column plate_discipline_whiffs integer not null default 0 check (plate_discipline_whiffs >= 0);

create table public."2026_game_stats" partition of public.game_stats for values in (2026);
create table public."2026_team_stats" partition of public.team_game_stats for values in (2026);
create table public."2026_player_stats" partition of public.player_game_stats for values in (2026);

create index game_stats_season_official_date_idx on public.game_stats (season, official_date);
create index game_stats_home_team_season_date_idx on public.game_stats (home_team_id, season, official_date);
create index game_stats_away_team_season_date_idx on public.game_stats (away_team_id, season, official_date);
create index team_game_stats_team_season_date_idx on public.team_game_stats (team_id, season, official_date);
create index team_game_stats_game_side_idx on public.team_game_stats (season, game_pk, team_side);
create index player_game_stats_player_role_season_date_idx on public.player_game_stats (player_id, player_role, season, official_date);
create index player_game_stats_team_season_date_idx on public.player_game_stats (team_id, season, official_date);
create index player_game_stats_game_team_fk_idx on public.player_game_stats (season, game_pk, team_id);

alter table public.game_stats enable row level security;
alter table public.team_game_stats enable row level security;
alter table public.player_game_stats enable row level security;
alter table public."2026_game_stats" enable row level security;
alter table public."2026_team_stats" enable row level security;
alter table public."2026_player_stats" enable row level security;

create view public.season_team_totals
with (security_invoker = true) as
select
    season,
    team_id,
    max(team_name) as team_name,
    max(team_abbreviation) as team_abbreviation,
    count(*) as games,
    sum(runs) as runs,
    sum(runs_against) as runs_against,
    sum(plate_appearances) as plate_appearances,
    sum(at_bats) as at_bats,
    sum(hits) as hits,
    sum(total_bases) as total_bases,
    sum(walks) as walks,
    sum(strikeouts) as strikeouts,
    sum(x_hits) as x_hits,
    sum(x_total_bases) as x_total_bases,
    sum(x_weighted_times_on_base) as x_weighted_times_on_base,
    sum(x_woba_denominator) as x_woba_denominator,
    sum(x_runs_created) as x_runs_created,
    sum(quality_adjusted_runs_for) as quality_adjusted_runs_for,
    sum(expected_runs_allowed) as expected_runs_allowed,
    sum(quality_adjusted_runs_allowed) as quality_adjusted_runs_allowed,
    case when sum(at_bats) = 0 then 0 else sum(hits)::double precision / sum(at_bats) end as batting_average,
    case when sum(at_bats) = 0 then 0 else sum(total_bases)::double precision / sum(at_bats) end as slugging_percentage,
    case when sum(at_bats) = 0 then 0 else sum(x_hits) / sum(at_bats) end as x_ba,
    case when sum(at_bats) = 0 then 0 else sum(x_total_bases) / sum(at_bats) end as x_slg,
    case when sum(x_woba_denominator) = 0 then 0 else sum(x_weighted_times_on_base) / sum(x_woba_denominator) end as x_woba
from public.team_game_stats
group by season, team_id;

create view public.season_player_batting_totals
with (security_invoker = true) as
select
    season,
    player_id,
    max(full_name) as full_name,
    count(*) as games,
    sum(plate_appearances) as plate_appearances,
    sum(at_bats) as at_bats,
    sum(hits) as hits,
    sum(total_bases) as total_bases,
    sum(walks) as walks,
    sum(strikeouts) as strikeouts,
    sum(x_hits) as x_hits,
    sum(x_total_bases) as x_total_bases,
    sum(x_weighted_times_on_base) as x_weighted_times_on_base,
    sum(x_woba_denominator) as x_woba_denominator,
    sum(x_runs_created) as x_runs_created,
    sum(quality_adjusted_runs_for) as quality_adjusted_runs_for,
    case when sum(at_bats) = 0 then 0 else sum(hits)::double precision / sum(at_bats) end as batting_average,
    case when sum(at_bats) = 0 then 0 else sum(total_bases)::double precision / sum(at_bats) end as slugging_percentage,
    case when sum(at_bats) = 0 then 0 else sum(x_hits) / sum(at_bats) end as x_ba,
    case when sum(at_bats) = 0 then 0 else sum(x_total_bases) / sum(at_bats) end as x_slg,
    case when sum(x_woba_denominator) = 0 then 0 else sum(x_weighted_times_on_base) / sum(x_woba_denominator) end as x_woba
from public.player_game_stats
where player_role = 'batter'
group by season, player_id;

create view public.season_player_pitching_totals
with (security_invoker = true) as
select
    season,
    player_id,
    max(full_name) as full_name,
    count(*) as games,
    sum(batters_faced) as batters_faced,
    sum(outs) as outs,
    sum(hits_against) as hits_against,
    sum(walks_allowed) as walks_allowed,
    sum(strikeouts) as strikeouts,
    sum(home_runs_allowed) as home_runs_allowed,
    sum(x_hits_allowed) as x_hits_allowed,
    sum(x_total_bases_allowed) as x_total_bases_allowed,
    sum(x_weighted_times_on_base_allowed) as x_weighted_times_on_base_allowed,
    sum(x_woba_denominator_allowed) as x_woba_denominator_allowed,
    sum(expected_runs_against) as expected_runs_against,
    sum(quality_adjusted_runs_allowed) as quality_adjusted_runs_allowed,
    case when sum(batters_faced) = 0 then 0 else sum(strikeouts)::double precision / sum(batters_faced) end as strikeout_rate,
    case when sum(batters_faced) = 0 then 0 else sum(walks_allowed)::double precision / sum(batters_faced) end as walk_rate,
    case when sum(x_at_bats_allowed) = 0 then 0 else sum(x_hits_allowed) / sum(x_at_bats_allowed) end as x_ba_allowed,
    case when sum(x_at_bats_allowed) = 0 then 0 else sum(x_total_bases_allowed) / sum(x_at_bats_allowed) end as x_slg_allowed,
    case when sum(x_woba_denominator_allowed) = 0 then 0 else sum(x_weighted_times_on_base_allowed) / sum(x_woba_denominator_allowed) end as x_woba_allowed
from public.player_game_stats
where player_role = 'pitcher'
group by season, player_id;

create view public.career_player_batting_totals
with (security_invoker = true) as
select
    player_id,
    max(full_name) as full_name,
    count(distinct season) as seasons,
    count(*) as games,
    sum(plate_appearances) as plate_appearances,
    sum(at_bats) as at_bats,
    sum(hits) as hits,
    sum(total_bases) as total_bases,
    sum(walks) as walks,
    sum(strikeouts) as strikeouts,
    sum(x_hits) as x_hits,
    sum(x_total_bases) as x_total_bases,
    sum(x_weighted_times_on_base) as x_weighted_times_on_base,
    sum(x_woba_denominator) as x_woba_denominator,
    sum(x_runs_created) as x_runs_created,
    sum(quality_adjusted_runs_for) as quality_adjusted_runs_for,
    case when sum(at_bats) = 0 then 0 else sum(hits)::double precision / sum(at_bats) end as batting_average,
    case when sum(at_bats) = 0 then 0 else sum(total_bases)::double precision / sum(at_bats) end as slugging_percentage,
    case when sum(at_bats) = 0 then 0 else sum(x_hits) / sum(at_bats) end as x_ba,
    case when sum(at_bats) = 0 then 0 else sum(x_total_bases) / sum(at_bats) end as x_slg,
    case when sum(x_woba_denominator) = 0 then 0 else sum(x_weighted_times_on_base) / sum(x_woba_denominator) end as x_woba
from public.player_game_stats
where player_role = 'batter'
group by player_id;

create view public.career_player_pitching_totals
with (security_invoker = true) as
select
    player_id,
    max(full_name) as full_name,
    count(distinct season) as seasons,
    count(*) as games,
    sum(batters_faced) as batters_faced,
    sum(outs) as outs,
    sum(hits_against) as hits_against,
    sum(walks_allowed) as walks_allowed,
    sum(strikeouts) as strikeouts,
    sum(home_runs_allowed) as home_runs_allowed,
    sum(x_hits_allowed) as x_hits_allowed,
    sum(x_total_bases_allowed) as x_total_bases_allowed,
    sum(x_weighted_times_on_base_allowed) as x_weighted_times_on_base_allowed,
    sum(x_woba_denominator_allowed) as x_woba_denominator_allowed,
    sum(expected_runs_against) as expected_runs_against,
    sum(quality_adjusted_runs_allowed) as quality_adjusted_runs_allowed,
    case when sum(batters_faced) = 0 then 0 else sum(strikeouts)::double precision / sum(batters_faced) end as strikeout_rate,
    case when sum(batters_faced) = 0 then 0 else sum(walks_allowed)::double precision / sum(batters_faced) end as walk_rate,
    case when sum(x_at_bats_allowed) = 0 then 0 else sum(x_hits_allowed) / sum(x_at_bats_allowed) end as x_ba_allowed,
    case when sum(x_at_bats_allowed) = 0 then 0 else sum(x_total_bases_allowed) / sum(x_at_bats_allowed) end as x_slg_allowed,
    case when sum(x_woba_denominator_allowed) = 0 then 0 else sum(x_weighted_times_on_base_allowed) / sum(x_woba_denominator_allowed) end as x_woba_allowed
from public.player_game_stats
where player_role = 'pitcher'
group by player_id;

comment on table public.game_stats is 'Partitioned parent for season-scoped game summaries.';
comment on table public.team_game_stats is 'Partitioned parent for per-game team stats with additive aggregation components.';
comment on table public.player_game_stats is 'Partitioned parent for per-game player stats with additive aggregation components.';
comment on table public."2026_game_stats" is '2026 partition of game_stats.';
comment on table public."2026_team_stats" is '2026 partition of team_game_stats.';
comment on table public."2026_player_stats" is '2026 partition of player_game_stats.';
