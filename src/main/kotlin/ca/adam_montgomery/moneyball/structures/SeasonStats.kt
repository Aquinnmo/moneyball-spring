package ca.adam_montgomery.moneyball.structures

data class ExpectedStandings(
    val season: Int,
    val teams: List<TeamStandingLine>,
)

data class TeamStandingLine(
    val teamId: Int,
    val gamesPlayed: Int,
    val wins: Int,
    val losses: Int,
    val winPct: Double,
    val expectedWins: Int,
    val expectedLosses: Int,
    val expectedWinPct: Double,
    val luck: Int,
)
