package ca.adam_montgomery.moneyball

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

private const val TEAM_A = 1 // home in all canned games
private const val TEAM_B = 2 // away in all canned games

private fun gameRow(homeExpWin: Double?, homeRuns: Int, awayRuns: Int): GameRow {
    val winner = actualWinnerTeamId(TEAM_A, TEAM_B, homeRuns, awayRuns)
    val expectedWinner = expectedWinnerTeamId(homeExpWin, TEAM_A, TEAM_B, homeRuns, awayRuns)
    return GameRow(
        gamePk = 1,
        season = 2025,
        officialDate = LocalDate.of(2025, 4, 1),
        homeTeamId = TEAM_A,
        awayTeamId = TEAM_B,
        homeRuns = homeRuns,
        awayRuns = awayRuns,
        homeExpWin = homeExpWin,
        winnerTeamId = winner,
        expectedWinnerTeamId = expectedWinner,
    )
}

class StandingsTests {

    @Test
    fun `aggregates wins, expected wins and luck across canned games`() {
        val games = listOf(
            // home clearly favored and wins: expected win for A, actual win for A
            gameRow(homeExpWin = 0.7, homeRuns = 5, awayRuns = 2),
            // home favored but loses: A "unlucky" -- expected win for A, actual win for B
            gameRow(homeExpWin = 0.6, homeRuns = 2, awayRuns = 3),
            // exact 0.5 tie, away wins on the scoreboard -> tie goes to actual winner (B) for both actual+expected
            gameRow(homeExpWin = 0.5, homeRuns = 1, awayRuns = 4),
            // null expWin, home wins on the scoreboard -> tie goes to actual winner (A) for both actual+expected
            gameRow(homeExpWin = null, homeRuns = 6, awayRuns = 1),
        )

        val standings = buildExpectedStandings(2025, games)

        assertEquals(2025, standings.season)
        val teamA = standings.teams.single { it.teamId == TEAM_A }
        val teamB = standings.teams.single { it.teamId == TEAM_B }

        // Actual: A won games 1 and 4 -> 2-2. B won games 2 and 3 -> 2-2.
        assertEquals(4, teamA.gamesPlayed)
        assertEquals(2, teamA.wins)
        assertEquals(2, teamA.losses)
        assertEquals(0.5, teamA.winPct, 0.0001)

        // Expected: A "should" win games 1 and 2 (favored), game 3 ties to actual winner B, game 4 ties to actual winner A.
        // So A's expected wins = games 1, 2, 4 = 3; B's expected wins = game 3 = 1.
        assertEquals(3, teamA.expectedWins)
        assertEquals(1, teamA.expectedLosses)
        assertEquals(0.75, teamA.expectedWinPct, 0.0001)
        assertEquals(2 - 3, teamA.luck)

        assertEquals(4, teamB.gamesPlayed)
        assertEquals(2, teamB.wins)
        assertEquals(1, teamB.expectedWins)
        assertEquals(2 - 1, teamB.luck)

        // Sorted by expected wins desc.
        assertEquals(listOf(TEAM_A, TEAM_B), standings.teams.map { it.teamId })
    }
}
