package ca.adam_montgomery.moneyball

import ca.adam_montgomery.moneyball.structures.Batter
import ca.adam_montgomery.moneyball.structures.BattedBallProfile
import ca.adam_montgomery.moneyball.structures.ExpectedBattingLine
import ca.adam_montgomery.moneyball.structures.ExpectedPitchingLine
import ca.adam_montgomery.moneyball.structures.Pitcher
import ca.adam_montgomery.moneyball.structures.PlateDiscipline
import ca.adam_montgomery.moneyball.structures.ProcessedGame
import ca.adam_montgomery.moneyball.structures.Team
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.Types
import java.time.LocalDate
import java.util.Properties

data class PersistedGameResponse(
    val season: Int,
    val gamePk: Int,
    val gameRowsStored: Int,
    val teamRowsStored: Int,
    val playerRowsStored: Int,
    val game: ProcessedGame,
)

@Service
class GameStatsRepository(
    private val objectMapper: ObjectMapper,
    @Value("\${supabase.database.url:}") private val configuredDatabaseUrl: String,
    @Value("\${supabase.database.host:}") private val databaseHost: String,
    @Value("\${supabase.database.port:5432}") private val databasePort: Int,
    @Value("\${supabase.database.name:postgres}") private val databaseName: String,
    @Value("\${supabase.database.user:postgres}") private val databaseUser: String,
    @Value("\${supabase.database.password:}") private val databasePassword: String,
    @Value("\${supabase.database.ssl-mode:require}") private val sslMode: String,
) {
    fun requireConfigured() {
        if (configuredDatabaseUrl.isBlank() && (databaseHost.isBlank() || databasePassword.isBlank())) {
            throw IllegalStateException("Set SUPABASE_DB_URL or SUPABASE_DB_HOST plus SUPABASE_DB_PASSWORD before using persistence.")
        }
    }

    fun save(game: ProcessedGame): PersistedGameResponse {
        requireConfigured()

        val season = seasonFor(game)
        val officialDate = officialDateFor(game)

        connection().use { connection ->
            connection.autoCommit = false
            try {
                upsertGame(connection, season, officialDate, game)
                deleteExistingGameDetails(connection, season, game.gamePk)
                insertTeam(connection, season, game.gamePk, officialDate, "home", game.teams.home, game.teams.away.id)
                insertTeam(connection, season, game.gamePk, officialDate, "away", game.teams.away, game.teams.home.id)
                game.batters.forEach { batter -> insertBatter(connection, season, game.gamePk, officialDate, game, batter) }
                game.pitchers.forEach { pitcher -> insertPitcher(connection, season, game.gamePk, officialDate, game, pitcher) }
                connection.commit()
            } catch (ex: Exception) {
                connection.rollback()
                throw ex
            }
        }

        return PersistedGameResponse(
            season = season,
            gamePk = game.gamePk,
            gameRowsStored = 1,
            teamRowsStored = 2,
            playerRowsStored = game.batters.size + game.pitchers.size,
            game = game,
        )
    }

    private fun connection(): Connection {
        val jdbcUrl = jdbcUrl()

        if (configuredDatabaseUrl.isNotBlank() && databasePassword.isBlank()) {
            return DriverManager.getConnection(jdbcUrl)
        }

        val props = Properties()
        if (databaseUser.isNotBlank()) props["user"] = databaseUser
        if (databasePassword.isNotBlank()) props["password"] = databasePassword
        return if (props.isEmpty) DriverManager.getConnection(jdbcUrl) else DriverManager.getConnection(jdbcUrl, props)
    }

    private fun jdbcUrl(): String {
        val configured = configuredDatabaseUrl.trim()
        if (configured.isNotBlank()) {
            return when {
                configured.startsWith("jdbc:") -> configured
                configured.startsWith("postgresql://") -> "jdbc:$configured"
                configured.startsWith("postgres://") -> "jdbc:postgresql://${configured.removePrefix("postgres://")}"
                else -> configured
            }
        }

        requireConfigured()
        return "jdbc:postgresql://$databaseHost:$databasePort/$databaseName?sslmode=$sslMode"
    }

    private fun upsertGame(connection: Connection, season: Int, officialDate: LocalDate?, game: ProcessedGame) {
        val lineScore = game.summary.linescore
        val columns = listOf(
            "season", "game_pk", "official_date", "venue_id", "status",
            "home_team_id", "away_team_id", "home_runs", "away_runs",
            "home_hits", "away_hits", "home_errors", "away_errors",
            "home_left_on_base", "away_left_on_base", "home_expected_runs",
            "away_expected_runs", "home_quality_adjusted_runs", "away_quality_adjusted_runs",
            "home_expected_win_percentage", "away_expected_win_percentage",
            "home_deserved_run_differential", "away_deserved_run_differential",
            "is_stolen_game", "line_score", "shares", "differentials",
            "leaders", "expected_outcome", "source_payload", "updated_at",
        )
        val values = listOf(
            season,
            game.gamePk,
            officialDate,
            game.venue,
            game.status,
            game.teams.home.id,
            game.teams.away.id,
            game.teams.home.runs,
            game.teams.away.runs,
            lineScore.home.hits,
            lineScore.away.hits,
            lineScore.home.errors,
            lineScore.away.errors,
            lineScore.home.leftOnBase,
            lineScore.away.leftOnBase,
            game.summary.expectedOutcome.homeExpectedRuns,
            game.summary.expectedOutcome.awayExpectedRuns,
            game.summary.expectedOutcome.homeQualityAdjustedRuns,
            game.summary.expectedOutcome.awayQualityAdjustedRuns,
            game.summary.expectedOutcome.homeExpectedWinPercentage,
            game.summary.expectedOutcome.awayExpectedWinPercentage,
            game.summary.expectedOutcome.homeDeservedRunDifferential,
            game.summary.expectedOutcome.awayDeservedRunDifferential,
            game.isStolenGame,
            json(lineScore),
            json(game.summary.shares),
            json(game.summary.differentials),
            json(game.summary.leaders),
            json(game.summary.expectedOutcome),
            json(game),
        )

        val assignments = columns
            .filter { it !in setOf("season", "game_pk", "updated_at") }
            .joinToString(", ") { "$it = excluded.$it" }
        val sql = """
            insert into public.game_stats (${columns.joinToString(", ")})
            values (${placeholders(columns)})
            on conflict (season, game_pk) do update set
                $assignments,
                updated_at = now()
        """.trimIndent()

        connection.prepareStatement(sql).use { statement ->
            bind(statement, values + Now)
            statement.executeUpdate()
        }
    }

    private fun deleteExistingGameDetails(connection: Connection, season: Int, gamePk: Int) {
        connection.prepareStatement("delete from public.player_game_stats where season = ? and game_pk = ?").use {
            it.setInt(1, season)
            it.setInt(2, gamePk)
            it.executeUpdate()
        }
        connection.prepareStatement("delete from public.team_game_stats where season = ? and game_pk = ?").use {
            it.setInt(1, season)
            it.setInt(2, gamePk)
            it.executeUpdate()
        }
    }

    private fun insertTeam(
        connection: Connection,
        season: Int,
        gamePk: Int,
        officialDate: LocalDate?,
        teamSide: String,
        team: Team,
        opponentTeamId: Int,
    ) {
        val batting = team.batting
        val expectedBatting = team.expectedBatting
        val battedBall = team.battedBall
        val pitching = team.pitching
        val expectedPitching = team.expectedPitching
        val contactAllowed = team.contactAllowed

        val columns = listOf(
            "season", "game_pk", "official_date", "team_id", "team_side",
            "team_name", "team_abbreviation", "opponent_team_id", "runs",
            "runs_against", "hits", "errors", "left_on_base", "plate_appearances",
            "at_bats", "singles", "doubles", "triples", "home_runs", "walks",
            "hit_by_pitch", "strikeouts", "sac_flies", "total_bases", "x_ba",
            "w_oba", "x_slg", "w_ops", "expected_runs_for", "expected_runs_against",
            "expected_times_on_base", "expected_win_percentage", "expected_win_batting",
            "expected_win_pitching", "x_hits", "x_total_bases", "x_weighted_times_on_base",
            "x_woba_denominator", "x_runs_created", "x_linear_weight_runs",
            "quality_adjusted_runs_for", "contact_run_value", "discipline_run_value",
            "x_home_runs", "balls_in_play", "hard_hit_balls", "barrels",
            "sweet_spot_balls", "exit_velocity_sum", "exit_velocity_samples",
            "max_exit_velocity", "launch_angle_sum", "launch_angle_samples",
            "batters_faced", "outs", "pitches_thrown", "strikes_thrown",
            "balls_thrown", "hits_allowed", "walks_allowed", "hit_by_pitch_allowed",
            "strikeouts_pitched", "home_runs_allowed", "x_hits_allowed",
            "x_total_bases_allowed", "x_weighted_times_on_base_allowed",
            "x_at_bats_allowed", "x_woba_denominator_allowed", "expected_runs_allowed",
            "quality_adjusted_runs_allowed", "x_home_runs_allowed", "contact_run_value_allowed",
            "discipline_run_value_allowed", "run_prevention_value", "scoring_chances",
            "scoring_chance_conversions", "scoring_chance_conversion_rate", "batting",
            "expected_batting", "batted_ball", "plate_discipline", "pitching",
            "expected_pitching", "contact_allowed", "expected_outcome", "source_payload",
            "updated_at",
        )
        val values = listOf(
            season, gamePk, officialDate, team.id, teamSide,
            team.name, team.abbreviation, opponentTeamId, team.runs,
            team.runsAgainst, team.hits, team.errors, team.leftOnBase, team.nPA,
            batting.atBats, batting.singles, batting.doubles, batting.triples,
            batting.homeRuns, batting.walks, batting.hitByPitch, batting.strikeouts,
            batting.sacFlies, batting.totalBases, team.xBA, team.wOBA, team.xSLG,
            team.wOPS, team.expRunsFor, team.expRunsAgainst, team.expTimesOn,
            team.expWin, team.expWinBat, team.expWinPitch, expectedBatting.xHits,
            expectedBatting.xTotalBases, expectedBatting.xWeightedTimesOnBase,
            expectedBatting.xWobaDenominator, expectedBatting.xRunsCreated,
            expectedBatting.xLinearWeightRuns, expectedBatting.qualityAdjustedRuns,
            expectedBatting.contactRunValue, expectedBatting.disciplineRunValue,
            expectedBatting.xHomeRuns, battedBall.ballsInPlay, battedBall.hardHitBalls,
            battedBall.barrels, battedBall.sweetSpotBalls, battedBall.avgExitVelo * battedBall.exitVeloSamples,
            battedBall.exitVeloSamples, battedBall.maxExitVelo,
            battedBall.avgLaunchAngle * battedBall.launchAngleSamples,
            battedBall.launchAngleSamples, pitching.battersFaced, pitching.outs,
            pitching.pitches, pitching.strikes, pitching.balls, pitching.hitsAllowed,
            pitching.walksAllowed, pitching.hitByPitchAllowed, pitching.strikeouts,
            pitching.homeRunsAllowed, expectedPitching.xHitsAllowed,
            expectedPitching.xTotalBasesAllowed, expectedPitching.xWeightedTimesOnBaseAllowed,
            expectedPitching.xAtBatsAllowed, expectedPitching.xWobaDenominatorAllowed,
            expectedPitching.expectedRunsAllowed, expectedPitching.qualityAdjustedRunsAllowed,
            expectedPitching.xHomeRunsAllowed, expectedPitching.contactRunValueAllowed,
            expectedPitching.disciplineRunValueAllowed, expectedPitching.runPreventionValue,
            team.scoringChances, team.scoringChanceConversions, team.scoringChanceConversionRate,
            json(team.batting), json(team.expectedBatting), json(team.battedBall),
            json(team.plateDiscipline), json(team.pitching), json(team.expectedPitching),
            json(team.contactAllowed), json(team.expectedOutcome), json(team),
        )

        insert(connection, "public.team_game_stats", columns, values)
    }

    private fun insertBatter(
        connection: Connection,
        season: Int,
        gamePk: Int,
        officialDate: LocalDate?,
        game: ProcessedGame,
        batter: Batter,
    ) {
        val team = if (batter.onHomeTeam) game.teams.home else game.teams.away
        val values = basePlayerValues(season, gamePk, officialDate, batter.id, "batter", team, batter.onHomeTeam) + listOf(
            batter.fullName, batter.firstName, batter.lastName, batter.primaryNumber, batter.position,
            batter.batHand, null, batter.nPA, batter.batting.atBats, batter.batting.singles,
            batter.batting.doubles, batter.batting.triples, batter.batting.homeRuns,
            batter.batting.walks, batter.batting.hitByPitch, batter.batting.sacFlies,
            batter.batting.totalBases, 0, 0, batter.hits, batter.runs, batter.errors,
            0, 0, 0, batter.batting.strikeouts, 0, batter.xBa, batter.wOBA, batter.xSLG,
            batter.wOPS, batter.expTimesOnBase, batter.expBases, 0.0,
            batter.maxExitVelo, batter.avgExitVelo, batter.battedBall.avgLaunchAngle,
            batter.avgBatSpeed, batter.maxBatSpeed, batter.rispPlateAppearances,
            batter.rispConversions, batter.rispConversionRate,
        ) + expectedBattingValues(batter.expected) +
            emptyPitchingExpectedValues() +
            battedBallValues(batter.battedBall) +
            emptyBattedBallValues() +
            plateDisciplineValues(batter.plateDiscipline) +
            playerJsonValues(batter.batting, batter.expected, batter.battedBall, null, null, null, batter.plateDiscipline, batter)

        insert(connection, "public.player_game_stats", playerColumns, values)
    }

    private fun insertPitcher(
        connection: Connection,
        season: Int,
        gamePk: Int,
        officialDate: LocalDate?,
        game: ProcessedGame,
        pitcher: Pitcher,
    ) {
        val team = if (pitcher.onHomeTeam) game.teams.home else game.teams.away
        val values = basePlayerValues(season, gamePk, officialDate, pitcher.id, "pitcher", team, pitcher.onHomeTeam) + listOf(
            pitcher.fullName, pitcher.firstName, pitcher.lastName, pitcher.primaryNumber, null,
            null, pitcher.pitchHand, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            pitcher.battersFaced, pitcher.outs, 0, 0, 0, pitcher.hitsAgainst.toInt(),
            pitcher.pitching.walksAllowed, pitcher.pitching.hitByPitchAllowed,
            pitcher.strikeouts.toInt(), pitcher.pitching.homeRunsAllowed, pitcher.xBA,
            pitcher.wOBA, pitcher.xSLG, pitcher.wOPS, pitcher.expTimesOnBase,
            pitcher.expBases, pitcher.expRunsAgainst, pitcher.maxExitVelo,
            pitcher.avgExitVelo, pitcher.avgLA, pitcher.avgBatSpeed, pitcher.maxBatSpeed,
            0, 0, 0.0,
        ) + emptyBattingExpectedValues() +
            expectedPitchingValues(pitcher.expected) +
            emptyBattedBallValues() +
            battedBallValues(pitcher.contactAllowed) +
            plateDisciplineValues(pitcher.plateDiscipline) +
            playerJsonValues(null, null, null, pitcher.pitching, pitcher.expected, pitcher.contactAllowed, pitcher.plateDiscipline, pitcher)

        insert(connection, "public.player_game_stats", playerColumns, values)
    }

    private fun basePlayerValues(
        season: Int,
        gamePk: Int,
        officialDate: LocalDate?,
        playerId: Int,
        playerRole: String,
        team: Team,
        onHomeTeam: Boolean,
    ): List<Any?> = listOf(season, gamePk, officialDate, playerId, playerRole, team.id, if (onHomeTeam) "home" else "away")

    private fun expectedBattingValues(expected: ExpectedBattingLine): List<Any?> = listOf(
        expected.xHits,
        expected.xTotalBases,
        expected.xWeightedTimesOnBase,
        expected.xWobaDenominator,
        expected.xRunsCreated,
        expected.xLinearWeightRuns,
        expected.qualityAdjustedRuns,
        expected.contactRunValue,
        expected.disciplineRunValue,
        expected.xHomeRuns,
    )

    private fun emptyBattingExpectedValues(): List<Any?> = List(10) { 0 }

    private fun expectedPitchingValues(expected: ExpectedPitchingLine): List<Any?> = listOf(
        expected.xHitsAllowed,
        expected.xTotalBasesAllowed,
        expected.xWeightedTimesOnBaseAllowed,
        expected.xAtBatsAllowed,
        expected.xWobaDenominatorAllowed,
        expected.qualityAdjustedRunsAllowed,
        expected.xHomeRunsAllowed,
        expected.contactRunValueAllowed,
        expected.disciplineRunValueAllowed,
        expected.runPreventionValue,
    )

    private fun emptyPitchingExpectedValues(): List<Any?> = List(10) { 0 }

    private fun battedBallValues(profile: BattedBallProfile): List<Any?> = listOf(
        profile.ballsInPlay,
        profile.hardHitBalls,
        profile.barrels,
        profile.sweetSpotBalls,
        profile.avgExitVelo * profile.exitVeloSamples,
        profile.exitVeloSamples,
        profile.avgLaunchAngle * profile.launchAngleSamples,
        profile.launchAngleSamples,
    )

    private fun emptyBattedBallValues(): List<Any?> = List(8) { 0 }

    private fun plateDisciplineValues(discipline: PlateDiscipline): List<Any?> = listOf(
        discipline.pitches,
        discipline.strikes,
        discipline.balls,
        discipline.swings,
        discipline.whiffs,
    )

    private fun playerJsonValues(
        batting: Any?,
        expectedBatting: Any?,
        battedBall: Any?,
        pitching: Any?,
        expectedPitching: Any?,
        contactAllowed: Any?,
        plateDiscipline: Any,
        sourcePayload: Any,
    ): List<Any?> = listOf(
        json(batting ?: emptyMap<String, Any>()),
        json(expectedBatting ?: emptyMap<String, Any>()),
        json(battedBall ?: emptyMap<String, Any>()),
        json(pitching ?: emptyMap<String, Any>()),
        json(expectedPitching ?: emptyMap<String, Any>()),
        json(contactAllowed ?: emptyMap<String, Any>()),
        json(plateDiscipline),
        json(sourcePayload),
    )

    private fun insert(connection: Connection, table: String, columns: List<String>, values: List<Any?>) {
        val sql = "insert into $table (${columns.joinToString(", ")}) values (${placeholders(columns)})"
        connection.prepareStatement(sql).use { statement ->
            bind(statement, values + Now)
            statement.executeUpdate()
        }
    }

    private fun placeholders(columns: List<String>): String = columns.joinToString(", ") { column ->
        when (column) {
            "line_score", "shares", "differentials", "leaders", "expected_outcome",
            "source_payload", "batting", "expected_batting", "batted_ball",
            "plate_discipline", "pitching", "expected_pitching", "contact_allowed" -> "cast(? as jsonb)"
            "updated_at" -> "now()"
            else -> "?"
        }
    }

    private fun bind(statement: PreparedStatement, values: List<Any?>) {
        var parameterIndex = 1
        values.filterNot { it === Now }.forEach { value ->
            when (value) {
                null -> statement.setNull(parameterIndex, Types.NULL)
                is LocalDate -> statement.setObject(parameterIndex, value)
                else -> statement.setObject(parameterIndex, value)
            }
            parameterIndex++
        }
    }

    private fun seasonFor(game: ProcessedGame): Int =
        listOf(game.dateTime.officialDate, game.dateTime.originalDate)
            .firstNotNullOfOrNull { value -> value?.take(4)?.toIntOrNull() }
            ?: LocalDate.now().year

    private fun officialDateFor(game: ProcessedGame): LocalDate? =
        listOf(game.dateTime.officialDate, game.dateTime.originalDate)
            .firstNotNullOfOrNull { value -> value?.let { runCatching { LocalDate.parse(it) }.getOrNull() } }

    private fun json(value: Any): String = objectMapper.writeValueAsString(value)

    private object Now

    private companion object {
        val playerColumns = listOf(
            "season", "game_pk", "official_date", "player_id", "player_role", "team_id", "team_side",
            "full_name", "first_name", "last_name", "primary_number", "position", "bat_hand", "pitch_hand",
            "plate_appearances", "at_bats", "singles", "doubles", "triples", "home_runs", "walks",
            "hit_by_pitch", "sac_flies", "total_bases", "batters_faced", "outs", "hits", "runs",
            "errors", "hits_against", "walks_allowed", "hit_by_pitch_allowed", "strikeouts",
            "home_runs_allowed", "x_ba", "w_oba", "x_slg", "w_ops", "expected_times_on_base",
            "expected_bases", "expected_runs_against", "max_exit_velocity", "average_exit_velocity",
            "average_launch_angle", "average_bat_speed", "max_bat_speed", "risp_plate_appearances",
            "risp_conversions", "risp_conversion_rate", "x_hits", "x_total_bases",
            "x_weighted_times_on_base", "x_woba_denominator", "x_runs_created", "x_linear_weight_runs",
            "quality_adjusted_runs_for", "contact_run_value", "discipline_run_value", "x_home_runs",
            "x_hits_allowed", "x_total_bases_allowed", "x_weighted_times_on_base_allowed",
            "x_at_bats_allowed", "x_woba_denominator_allowed", "quality_adjusted_runs_allowed",
            "x_home_runs_allowed", "contact_run_value_allowed", "discipline_run_value_allowed",
            "run_prevention_value", "balls_in_play", "hard_hit_balls", "barrels", "sweet_spot_balls",
            "exit_velocity_sum", "exit_velocity_samples", "launch_angle_sum", "launch_angle_samples",
            "balls_in_play_allowed", "hard_hit_balls_allowed", "barrels_allowed", "sweet_spot_balls_allowed",
            "exit_velocity_sum_allowed", "exit_velocity_samples_allowed", "launch_angle_sum_allowed",
            "launch_angle_samples_allowed", "plate_discipline_pitches", "plate_discipline_strikes",
            "plate_discipline_balls", "plate_discipline_swings", "plate_discipline_whiffs",
            "batting", "expected_batting", "batted_ball", "pitching", "expected_pitching",
            "contact_allowed", "plate_discipline", "source_payload", "updated_at",
        )
    }
}
