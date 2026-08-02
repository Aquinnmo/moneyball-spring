package ca.adam_montgomery.moneyball

import ca.adam_montgomery.moneyball.structures.ExpectedStandings
import ca.adam_montgomery.moneyball.structures.ProcessedGame
import ca.adam_montgomery.moneyball.structures.Team
import ca.adam_montgomery.moneyball.structures.TeamStandingLine
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.ObjectMapper
import java.time.LocalDate

data class GameRow(
    val gamePk: Long,
    val season: Int,
    val officialDate: LocalDate,
    val homeTeamId: Int,
    val awayTeamId: Int,
    val homeRuns: Int,
    val awayRuns: Int,
    val homeExpWin: Double?,
    val winnerTeamId: Int,
    val expectedWinnerTeamId: Int,
)

/** Actual winner by runs. Baseball games don't tie, but if runs are equal we default to the home team. */
fun actualWinnerTeamId(homeTeamId: Int, awayTeamId: Int, homeRuns: Int, awayRuns: Int): Int =
    if (homeRuns >= awayRuns) homeTeamId else awayTeamId

/** Discrete expected-winner rule: home if expWin > 0.5, away if < 0.5, else (tie or null) the actual winner. */
fun expectedWinnerTeamId(homeExpWin: Double?, homeTeamId: Int, awayTeamId: Int, homeRuns: Int, awayRuns: Int): Int =
    when {
        homeExpWin != null && homeExpWin > 0.5 -> homeTeamId
        homeExpWin != null && homeExpWin < 0.5 -> awayTeamId
        else -> actualWinnerTeamId(homeTeamId, awayTeamId, homeRuns, awayRuns)
    }

/** Discrete per-team aggregation over a season's games; expected winner is read from the stored column. */
fun buildExpectedStandings(season: Int, games: List<GameRow>): ExpectedStandings {
    data class Tally(var gamesPlayed: Int = 0, var wins: Int = 0, var expectedWins: Int = 0)

    val byTeam = mutableMapOf<Int, Tally>()
    for (game in games) {
        for (teamId in listOf(game.homeTeamId, game.awayTeamId)) {
            val tally = byTeam.getOrPut(teamId) { Tally() }
            tally.gamesPlayed++
            if (game.winnerTeamId == teamId) tally.wins++
            if (game.expectedWinnerTeamId == teamId) tally.expectedWins++
        }
    }

    val teams = byTeam.map { (teamId, tally) ->
        TeamStandingLine(
            teamId = teamId,
            gamesPlayed = tally.gamesPlayed,
            wins = tally.wins,
            losses = tally.gamesPlayed - tally.wins,
            winPct = if (tally.gamesPlayed > 0) tally.wins.toDouble() / tally.gamesPlayed else 0.0,
            expectedWins = tally.expectedWins,
            expectedLosses = tally.gamesPlayed - tally.expectedWins,
            expectedWinPct = if (tally.gamesPlayed > 0) tally.expectedWins.toDouble() / tally.gamesPlayed else 0.0,
            luck = tally.wins - tally.expectedWins,
        )
    }.sortedByDescending { it.expectedWins }

    return ExpectedStandings(season = season, teams = teams)
}

@Repository
class GameRepository(private val jdbcTemplate: JdbcTemplate, private val objectMapper: ObjectMapper) {

    @Transactional
    fun saveProcessedGame(gamePk: Int, season: Int, officialDate: LocalDate, game: ProcessedGame) {
        val home = game.teams.home
        val away = game.teams.away
        val winnerTeamId = actualWinnerTeamId(home.id, away.id, home.runs, away.runs)
        val expectedWinnerTeamId = expectedWinnerTeamId(home.expWin, home.id, away.id, home.runs, away.runs)

        jdbcTemplate.update(
            """
            INSERT INTO game (game_pk, season, official_date, home_team_id, away_team_id, home_runs, away_runs,
                home_exp_win, winner_team_id, expected_winner_team_id, processed_at, data)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), ?::jsonb)
            ON CONFLICT (game_pk) DO UPDATE SET
                season = EXCLUDED.season, official_date = EXCLUDED.official_date,
                home_team_id = EXCLUDED.home_team_id, away_team_id = EXCLUDED.away_team_id,
                home_runs = EXCLUDED.home_runs, away_runs = EXCLUDED.away_runs,
                home_exp_win = EXCLUDED.home_exp_win, winner_team_id = EXCLUDED.winner_team_id,
                expected_winner_team_id = EXCLUDED.expected_winner_team_id,
                processed_at = EXCLUDED.processed_at, data = EXCLUDED.data
            """,
            gamePk, season, officialDate, home.id, away.id, home.runs, away.runs,
            home.expWin, winnerTeamId, expectedWinnerTeamId, objectMapper.writeValueAsString(game),
        )

        upsertTeam(gamePk, season, officialDate, home)
        upsertTeam(gamePk, season, officialDate, away)

        game.batters.forEach { batter ->
            val teamId = if (batter.onHomeTeam) home.id else away.id
            jdbcTemplate.update(
                """
                INSERT INTO batter_game (game_pk, player_id, team_id, season, pa, data)
                VALUES (?, ?, ?, ?, ?, ?::jsonb)
                ON CONFLICT (game_pk, player_id) DO UPDATE SET
                    team_id = EXCLUDED.team_id, season = EXCLUDED.season, pa = EXCLUDED.pa, data = EXCLUDED.data
                """,
                gamePk, batter.id, teamId, season, batter.nPA, objectMapper.writeValueAsString(batter),
            )
        }

        game.pitchers.forEach { pitcher ->
            val teamId = if (pitcher.onHomeTeam) home.id else away.id
            jdbcTemplate.update(
                """
                INSERT INTO pitcher_game (game_pk, player_id, team_id, season, batters_faced, data)
                VALUES (?, ?, ?, ?, ?, ?::jsonb)
                ON CONFLICT (game_pk, player_id) DO UPDATE SET
                    team_id = EXCLUDED.team_id, season = EXCLUDED.season, batters_faced = EXCLUDED.batters_faced,
                    data = EXCLUDED.data
                """,
                gamePk, pitcher.id, teamId, season, pitcher.battersFaced, objectMapper.writeValueAsString(pitcher),
            )
        }
    }

    private fun upsertTeam(gamePk: Int, season: Int, officialDate: LocalDate, team: Team) {
        jdbcTemplate.update(
            """
            INSERT INTO team_game (game_pk, team_id, season, official_date, data)
            VALUES (?, ?, ?, ?, ?::jsonb)
            ON CONFLICT (game_pk, team_id) DO UPDATE SET
                season = EXCLUDED.season, official_date = EXCLUDED.official_date, data = EXCLUDED.data
            """,
            gamePk, team.id, season, officialDate, objectMapper.writeValueAsString(team),
        )
    }

    fun existingGamePks(season: Int): Set<Long> =
        jdbcTemplate.queryForList("SELECT game_pk FROM game WHERE season = ?", Long::class.java, season).toSet()

    fun gamesForSeason(season: Int): List<GameRow> =
        jdbcTemplate.query(
            """
            SELECT game_pk, season, official_date, home_team_id, away_team_id, home_runs, away_runs,
                home_exp_win, winner_team_id, expected_winner_team_id
            FROM game WHERE season = ?
            """,
            { rs, _ ->
                GameRow(
                    gamePk = rs.getLong("game_pk"),
                    season = rs.getInt("season"),
                    officialDate = rs.getDate("official_date").toLocalDate(),
                    homeTeamId = rs.getInt("home_team_id"),
                    awayTeamId = rs.getInt("away_team_id"),
                    homeRuns = rs.getInt("home_runs"),
                    awayRuns = rs.getInt("away_runs"),
                    homeExpWin = rs.getObject("home_exp_win") as Double?,
                    winnerTeamId = rs.getInt("winner_team_id"),
                    expectedWinnerTeamId = rs.getInt("expected_winner_team_id"),
                )
            },
            season,
        )
}
