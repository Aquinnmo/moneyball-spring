package ca.adam_montgomery.moneyball.structures

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class SeasonsResponse(
    val seasons: List<SeasonInfo> = emptyList(),
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class SeasonInfo(
    val seasonId: String? = null,
    val regularSeasonStartDate: String? = null,
)

data class Schedule (
    val totalItems: Int,
    val totalEvents: Int,
    val totalGames: Int,
    val totalGamesInProgress: Int,
    val dates: List<ScheduleDate>
)

data class ScheduleDate(
    val date: String, //can this be parsed to a date object???
    val totalItems: Int,
    val totalEvents: Int,
    val totalGamesInProgress: Int,
    val games: List<Game>,
)

data class Game(
    val gamePk: Int,
    val gameGuid: String,
    val link: String,
    val gameType: String,
    val season: String,
    val gameDate: String,
    val officialDate: String,
    val status: Status,
    val teams: Teams,
    val venue: Venue,
    val gameNumber: Int,
    // Everything below is descriptive only — nothing reads it. Season-wide schedule ranges include
    // Exhibition/WBC/All-Star entries that omit several of these, so they all default.
    val publicFacing: String = "",
    val gamedayType: String = "",
    val tiebreaker: String = "",
    val calendarEventID: String = "",
    val seasonDisplay: String = "",
    val dayNight: String = "",
    val scheduledInnings: Int = 9,
    val reverseHomeAwayStatus: Boolean = false,
    val inningBreakLength: Int = 0,
    val gamesInSeries: Int = 0,
    val seriesGameNumber: Int = 0,
    val seriesDescription: String = "",
    val recordSource: String = "",
)

data class Status(
    val abstractGameState: String,
    val codedGameState: String,
    val detailedState: String,
    val statusCode: String,
    val startTimeTBD: Boolean,
    val abstractGameCode: String,
)

data class Teams(
    val away: TeamGameData,
    val home: TeamGameData
)

data class TeamGameData(
    val team: TeamInfo,
    val leagueRecord: LeagueRecord,
    val splitSquad: Boolean,
    val seriesNumber: Int = 0, // absent on Exhibition/WBC entries (gameType "E") in a season-wide schedule range
)

data class TeamInfo(
    val id: Int,
    val name: String,
)

data class LeagueRecord(
    val wins: Int,
    val losses: Int,
    val pct: String,
)


data class Venue(
    val id: Int,
    val name: String,
)