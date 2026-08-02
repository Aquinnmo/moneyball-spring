package ca.adam_montgomery.moneyball

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GameRepositoryTests {

    @Test
    fun `home team wins when expWin above half`() {
        assertEquals(1, expectedWinnerTeamId(0.6, homeTeamId = 1, awayTeamId = 2, homeRuns = 3, awayRuns = 5))
    }

    @Test
    fun `away team wins when expWin below half`() {
        assertEquals(2, expectedWinnerTeamId(0.4, homeTeamId = 1, awayTeamId = 2, homeRuns = 5, awayRuns = 3))
    }

    @Test
    fun `tie at exactly half goes to actual winner`() {
        assertEquals(2, expectedWinnerTeamId(0.5, homeTeamId = 1, awayTeamId = 2, homeRuns = 3, awayRuns = 5))
        assertEquals(1, expectedWinnerTeamId(0.5, homeTeamId = 1, awayTeamId = 2, homeRuns = 5, awayRuns = 3))
    }

    @Test
    fun `null expWin goes to actual winner`() {
        assertEquals(2, expectedWinnerTeamId(null, homeTeamId = 1, awayTeamId = 2, homeRuns = 3, awayRuns = 5))
        assertEquals(1, expectedWinnerTeamId(null, homeTeamId = 1, awayTeamId = 2, homeRuns = 5, awayRuns = 3))
    }
}
