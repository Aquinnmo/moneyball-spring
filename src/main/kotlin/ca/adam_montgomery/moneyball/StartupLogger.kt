package ca.adam_montgomery.moneyball

import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.ApplicationListener
import org.springframework.stereotype.Component
import java.lang.management.ManagementFactory
import kotlin.math.roundToLong

@Component
class StartupLogger : ApplicationListener<ApplicationReadyEvent> {
    private val logger = LoggerFactory.getLogger(StartupLogger::class.java)
    private val runtimeMxBean = ManagementFactory.getRuntimeMXBean()

    override fun onApplicationEvent(event: ApplicationReadyEvent) {
        val springStartupMs = event.timeTaken?.toMillis() ?: -1L
        val processStartupMs = runtimeMxBean.uptime

        logger.info(
            "Cold boot ready in {} ms (Spring context {} ms)",
            processStartupMs.roundToNearestMillisecond(),
            springStartupMs.roundToNearestMillisecond(),
        )
    }

    private fun Long.roundToNearestMillisecond(): Long = toDouble().roundToLong()
}
