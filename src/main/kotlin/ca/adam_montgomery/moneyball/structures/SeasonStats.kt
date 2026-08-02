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

data class SeasonBatterLine(
    val playerId: Int,
    val name: String,
    val year: Int,
    val pa: Int,
    val bip: Int,
    val ba: Double,
    val estBa: Double,
    val baMinusEstBaDiff: Double,
    val slg: Double,
    val estSlg: Double,
    val slgMinusEstSlgDiff: Double,
    val woba: Double,
    val estWoba: Double,
    val wobaMinusEstWobaDiff: Double,
)

data class SeasonPitcherLine(
    val playerId: Int,
    val name: String,
    val year: Int,
    val pa: Int,
    val bip: Int,
    val ba: Double,
    val estBa: Double,
    val baMinusEstBaDiff: Double,
    val slg: Double,
    val estSlg: Double,
    val slgMinusEstSlgDiff: Double,
    val woba: Double,
    val estWoba: Double,
    val wobaMinusEstWobaDiff: Double,
    val era: Double,
    val xEra: Double,
    val eraMinusXEraDiff: Double,
)

data class SeasonTeamLine(
    val team: String,
    val teamAbbreviation: String?,
    val year: Int,
    val pa: Int,
    val bip: Int,
    val ba: Double,
    val estBa: Double,
    val baMinusEstBaDiff: Double,
    val slg: Double,
    val estSlg: Double,
    val slgMinusEstSlgDiff: Double,
    val woba: Double,
    val estWoba: Double,
    val wobaMinusEstWobaDiff: Double,
    // Allowed side, from Savant's pitcher-team CSV (same columns, opponent's results).
    val paAllowed: Int,
    val bipAllowed: Int,
    val baAllowed: Double,
    val estBaAllowed: Double,
    val baAllowedMinusEstBaAllowedDiff: Double,
    val slgAllowed: Double,
    val estSlgAllowed: Double,
    val slgAllowedMinusEstSlgAllowedDiff: Double,
    val wobaAllowed: Double,
    val estWobaAllowed: Double,
    val wobaAllowedMinusEstWobaAllowedDiff: Double,
)
