CREATE TABLE IF NOT EXISTS game (
    game_pk BIGINT PRIMARY KEY,
    season INT NOT NULL,
    official_date DATE NOT NULL,
    home_team_id INT NOT NULL,
    away_team_id INT NOT NULL,
    home_runs INT NOT NULL,
    away_runs INT NOT NULL,
    home_exp_win DOUBLE PRECISION,
    winner_team_id INT NOT NULL,
    expected_winner_team_id INT NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL,
    data JSONB NOT NULL
);

CREATE TABLE IF NOT EXISTS team_game (
    game_pk BIGINT NOT NULL,
    team_id INT NOT NULL,
    season INT NOT NULL,
    official_date DATE NOT NULL,
    data JSONB NOT NULL,
    PRIMARY KEY (game_pk, team_id)
);

CREATE TABLE IF NOT EXISTS batter_game (
    game_pk BIGINT NOT NULL,
    player_id INT NOT NULL,
    team_id INT NOT NULL,
    season INT NOT NULL,
    pa INT NOT NULL,
    data JSONB NOT NULL,
    PRIMARY KEY (game_pk, player_id)
);

CREATE TABLE IF NOT EXISTS pitcher_game (
    game_pk BIGINT NOT NULL,
    player_id INT NOT NULL,
    team_id INT NOT NULL,
    season INT NOT NULL,
    batters_faced INT NOT NULL,
    data JSONB NOT NULL,
    PRIMARY KEY (game_pk, player_id)
);

CREATE INDEX IF NOT EXISTS idx_team_game_season_team ON team_game (season, team_id);
CREATE INDEX IF NOT EXISTS idx_batter_game_season_player ON batter_game (season, player_id);
CREATE INDEX IF NOT EXISTS idx_pitcher_game_season_player ON pitcher_game (season, player_id);
