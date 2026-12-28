package io.github.guluevruslan.bybb.ui.testing

import java.io.File

/**
 * Watches the resident memory of the test JVM and stops it before the machine runs out.
 *
 * Skia images live outside the Java heap, so a runaway rendering test can exhaust the
 * machine's memory without the JVM heap growing. This guard reads VmRSS from /proc and
 * halts the process when it goes above the configured limit. It must not touch Compose
 * or AWT.
 */
object MemoryGuard {
    private const val STATUS_FILE = "/proc/self/status"
    private const val SAMPLE_INTERVAL_MS = 200L
    private const val REPORT_GROWTH_MB = 20
    private const val DEFAULT_LIMIT_MB = 2048

    @Volatile
    private var started = false

    @Volatile
    private var peakMb = 0
    private var lastReportedMb = 0

    /** Starts the guard once. Does nothing when /proc is not available. */
    @Synchronized
    fun start() {
        if (started) return
        started = true
        val statusFile = File(STATUS_FILE)
        if (!statusFile.exists()) return
        val limitMb = System.getProperty("bybb.memoryLimitMb")?.toIntOrNull() ?: DEFAULT_LIMIT_MB
        Thread({ monitor(statusFile, limitMb) }, "bybb-memory-guard").apply {
            isDaemon = true
            start()
        }
        Runtime.getRuntime().addShutdownHook(
            Thread({ writeReport(limitMb, exceeded = isOverLimit(peakMb, limitMb)) }, "bybb-memory-report"),
        )
    }

    fun parseRssMb(status: String): Int? {
        val line = status.lineSequence().firstOrNull { it.startsWith("VmRSS:") } ?: return null
        val parts = line.trim().split(WHITESPACE)
        val kb = parts.getOrNull(1)?.toLongOrNull() ?: return null
        return (kb / 1024).toInt()
    }

    fun isOverLimit(rssMb: Int, limitMb: Int): Boolean = rssMb > limitMb

    private fun monitor(statusFile: File, limitMb: Int) {
        while (true) {
            val rssMb = runCatching { parseRssMb(statusFile.readText()) }.getOrNull()
            if (rssMb != null) {
                val report = synchronized(this) {
                    if (rssMb > peakMb) peakMb = rssMb
                    if (peakMb - lastReportedMb >= REPORT_GROWTH_MB) {
                        lastReportedMb = peakMb
                        true
                    } else {
                        false
                    }
                }
                if (report) writeReport(limitMb, exceeded = isOverLimit(peakMb, limitMb))
                if (isOverLimit(rssMb, limitMb)) {
                    writeReport(limitMb, exceeded = true)
                    System.err.println(
                        "UI test memory guard: RSS $rssMb MB is above the limit of $limitMb MB; stopping the test JVM",
                    )
                    Runtime.getRuntime().halt(134)
                }
            }
            Thread.sleep(SAMPLE_INTERVAL_MS)
        }
    }

    @Synchronized
    private fun writeReport(limitMb: Int, exceeded: Boolean) {
        val reportPath = System.getProperty("bybb.memoryReport") ?: return
        val file = File(reportPath)
        file.parentFile?.mkdirs()
        val lines = buildList {
            add("UI test peak RSS: $peakMb MB")
            add("UI test memory limit: $limitMb MB")
            if (exceeded) add("LIMIT EXCEEDED")
        }
        file.writeText(lines.joinToString("\n") + "\n")
    }

    private val WHITESPACE = Regex("\\s+")
}
