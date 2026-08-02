package ca.adam_montgomery.moneyball

import ca.adam_montgomery.moneyball.structures.ExpectedStandings
import ca.adam_montgomery.moneyball.structures.ProcessedGame
import ca.adam_montgomery.moneyball.structures.Schedule
import ca.adam_montgomery.moneyball.structures.SeasonBatterLine
import ca.adam_montgomery.moneyball.structures.SeasonPitcherLine
import ca.adam_montgomery.moneyball.structures.SeasonTeamLine
import ca.adam_montgomery.moneyball.structures.StatcastGame
import ca.adam_montgomery.moneyball.structures.Team
import ca.adam_montgomery.moneyball.structures.TeamWrapper
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Configuration
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import org.springframework.web.server.ResponseStatusException

@SpringBootApplication
@EnableScheduling
class MoneyballApplication

@Configuration
class CorsConfig : WebMvcConfigurer {
	override fun addCorsMappings(registry: CorsRegistry) {
		registry.addMapping("/**")
			.allowedOrigins(
				"https://adam-montgomery.ca",
				"http://localhost:5173",
				"https://aquinnmo.github.io",
			)
			.allowedMethods("HEAD", "GET", "POST", "PUT", "DELETE", "OPTIONS")
			.allowedHeaders("Authorization", "Content-Type")
			.allowCredentials(true)
			.maxAge(86400)
	}
}


fun main(args: Array<String>) {
	runApplication<MoneyballApplication>(*args)
}

@RestController
class APIInterface(
	private val statsAPI: StatsApiWrapper,
	private val statcastAPI: StatcastWrapper,
	private val gameRepository: GameRepository,
	private val savantAPI: SavantLeaderboardWrapper,
) {
	@GetMapping("expected-standings")
	fun expectedStandings(): ExpectedStandings = expectedStandingsForYear(LocalDate.now().year)

	@GetMapping("expected-standings/{year}")
	fun expectedStandingsForYear(@PathVariable year: Int): ExpectedStandings =
		buildExpectedStandings(year, gameRepository.gamesForSeason(year))

	@GetMapping("season/{year}/batters")
	fun seasonBatters(@PathVariable year: Int, @RequestParam(required = false) min: String?): List<SeasonBatterLine> =
		savantAPI.batters(year, min ?: "q")

	@GetMapping("season/{year}/pitchers")
	fun seasonPitchers(@PathVariable year: Int, @RequestParam(required = false) min: String?): List<SeasonPitcherLine> =
		savantAPI.pitchers(year, min ?: "q")

	@GetMapping("season/{year}/teams")
	fun seasonTeams(@PathVariable year: Int, @RequestParam(required = false) min: String?): List<SeasonTeamLine> =
		savantAPI.teams(year, min ?: "q")

	@GetMapping("today-schedule")
	fun todaySchedule(): Schedule? {
		print("hit today's schedule endpoint\n")

		val sched = statsAPI.getSchedule()
		print("successfully got today's schedule\n")
		return sched
	}

	@GetMapping("are-you-happy")
	fun gameStatcast(): String {
		print("hit health check :)")
		return "happy!"
	}

	@GetMapping("statcast-game={gamePk}")
	fun gameStatcast(@PathVariable gamePk: Int): StatcastGame? {
		print("hit get data for game $gamePk")
		return statcastAPI.getGameData(gamePk)
	}

	@GetMapping("game={gamePk}")
	fun getGame(@PathVariable gamePk: Int) : ProcessedGame {
		println("getting game data for $gamePk")
		val statcastData = statcastAPI.getGameData(gamePk)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No Statcast data found for game $gamePk")
		println("successfully got all statcast data for $gamePk")
		val basicData = statsAPI.getGame(gamePk)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No basic data found for game $gamePk")
		println("successfully got all game data for $gamePk")
		val pitchData = statcastAPI.fetchCSV(gamePk)
		if (pitchData.isEmpty()) {println("empty csv data for $gamePk")}
		println("successfully got all csv data for $gamePk")
		val game = processGame(statcastData, basicData, pitchData)
		print("successfully processed game data for $gamePk")
		return game
	}

	@GetMapping("today-games")
	fun todayGames(): List<ParsedGame>? {
		val sched = todaySchedule()
		print("successfully got today's schedule\n")
		return getGamesFromSchedule(sched)
	}

	@GetMapping("schedule/{date}")
	fun dateSchedule(
		@PathVariable
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
		date: LocalDate,
	): Schedule? {
		val scheduleDate = date.toString()
		print("hit schedule endpoint for date $scheduleDate\n")
		val sched = statsAPI.getSchedule(scheduleDate)
		print("successfully got schedule for date $scheduleDate\n")
		return sched
	}

	@GetMapping("games/{date}")
	fun dateGames(
		@PathVariable
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
		date: LocalDate,
	): List<ParsedGame>? {
		val sched = dateSchedule(date)
		print("successfully got games for date $date\n")
		return getGamesFromSchedule(sched)
	}

	fun getGamesFromSchedule(sched: Schedule?): List<ParsedGame>? {

		return sched?.dates?.flatMap { date ->
			date.games.map { game ->
				val scheduledStart = Instant.parse(game.gameDate)

				ParsedGame(
					gamePk = game.gamePk,
					teams = game.teams,
					venue = game.venue,
					gameDate = game.officialDate,
					officialDate = game.officialDate,
					scheduledStartUtc = DateTimeFormatter.ISO_INSTANT.format(scheduledStart),
					scheduledStartTimeUtc = DateTimeFormatter.ISO_LOCAL_TIME.withZone(ZoneOffset.UTC).format(scheduledStart),
				)
			}
		} ?: emptyList()
	}
}
