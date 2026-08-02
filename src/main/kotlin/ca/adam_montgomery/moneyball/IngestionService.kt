package ca.adam_montgomery.moneyball

import ca.adam_montgomery.moneyball.structures.Game
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import java.time.LocalDate
import kotlin.concurrent.thread

/**
 * Throttled, resumable backfill + daily top-up of processed games into Postgres.
 * ponytail: single background thread for all ingestion, on purpose — MLB/Savant rate limits
 * are the whole point of this service, never parallelize upstream calls.
 */
@Service
class IngestionService(
    private val statsAPI: StatsApiWrapper,
    private val statcastAPI: StatcastWrapper,
    private val repo: GameRepository,
    @Value("\${INGEST_ENABLED:true}") private val ingestEnabled: Boolean,
    @Value("\${INGEST_DELAY_MS:8000}") private val delayMs: Long,
    @Value("\${SEASON_START_DATE:}") private val seasonStartOverride: String,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(IngestionService::class.java)

    override fun run(args: ApplicationArguments) {
        if (!ingestEnabled) {
            log.info("Ingestion disabled (INGEST_ENABLED=false)")
            return
        }
        thread(name = "ingest-backfill", isDaemon = true) {
            val year = LocalDate.now().year
            val start = seasonStartDate(year)
            val end = LocalDate.now().toString()
            runIngest(start, end)
        }
    }

    @Scheduled(cron = "0 0 7 * * *", zone = "America/New_York")
    fun dailyTopUp() {
        if (!ingestEnabled) return
        val end = LocalDate.now()
        val start = end.minusDays(7)
        runIngest(start.toString(), end.toString())
    }

    private fun seasonStartDate(year: Int): String {
        if (seasonStartOverride.isNotBlank()) return seasonStartOverride
        return statsAPI.getSeasonStartDate(year) ?: "$year-03-01"
    }

    fun runIngest(startDate: String, endDate: String) {
        val season = LocalDate.parse(startDate).year
        val schedule = statsAPI.getSchedule(startDate, endDate)
        val existing = repo.existingGamePks(season)
        val candidates = schedule?.dates.orEmpty()
            .flatMap { it.games }
            .filter { it.gameType == "R" && it.status.abstractGameState == "Final" && it.gamePk.toLong() !in existing }

        log.info("Ingest run $startDate..$endDate: ${candidates.size} candidate game(s)")
        var consecutiveFailures = 0
        for (game in candidates) {
            try {
                ingestGame(game, season)
                consecutiveFailures = 0
            } catch (e: Exception) {
                consecutiveFailures++
                log.warn("Failed to ingest game ${game.gamePk} (failure #$consecutiveFailures): ${e.message}")
                if (consecutiveFailures >= 5) {
                    log.error("Aborting ingest run after 5 consecutive failures; next cycle resumes")
                    return
                }
                Thread.sleep(backoffMs(consecutiveFailures, e))
                continue
            }
            Thread.sleep(delayMs)
        }
    }

    private fun backoffMs(consecutiveFailures: Int, e: Exception): Long {
        val isThrottled = when (e) {
            is HttpClientErrorException -> e.statusCode.value() == 429 || e.statusCode.value() == 403
            is HttpServerErrorException -> true
            else -> false
        }
        if (!isThrottled) return delayMs
        return when (consecutiveFailures) {
            1 -> 30_000L
            2 -> 120_000L
            else -> 600_000L
        }
    }

    private fun ingestGame(game: Game, season: Int) {
        val statcastData = statcastAPI.getGameData(game.gamePk)
            ?: throw IllegalStateException("no statcast data for game ${game.gamePk}")
        val basicData = statsAPI.getGame(game.gamePk)
            ?: throw IllegalStateException("no basic game data for game ${game.gamePk}")
        val pitchData = statcastAPI.fetchCSV(game.gamePk)
        val processed = processGame(statcastData, basicData, pitchData)
        repo.saveProcessedGame(game.gamePk, season, LocalDate.parse(game.officialDate), processed)
    }
}
