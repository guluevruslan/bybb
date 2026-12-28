package io.github.guluevruslan.bybb.app.signal

import io.github.guluevruslan.bybb.data.SignalKind
import io.github.guluevruslan.bybb.data.WorkoutSignal
import java.io.File
import kotlin.time.Instant

/** A small private file with the workout signals that were already delivered. */
class SignalFileStore(private val file: File) : DeliveredSignalStore {
    override fun load(): Set<WorkoutSignal> =
        try {
            if (file.isFile) decodeDeliveredSignals(file.readText(Charsets.UTF_8)) else emptySet()
        } catch (_: Throwable) {
            emptySet()
        }

    override fun save(signals: Set<WorkoutSignal>) {
        val text = encodeDeliveredSignals(signals)
        val temporary = File(file.parentFile, file.name + ".tmp")
        temporary.writeText(text, Charsets.UTF_8)
        if (!temporary.renameTo(file)) {
            file.writeText(text, Charsets.UTF_8)
            temporary.delete()
        }
    }
}

internal fun encodeDeliveredSignals(signals: Set<WorkoutSignal>): String =
    signals.joinToString("\n") { signal ->
        "${signal.kind.name}|${signal.at.toEpochMilliseconds()}|${signal.itemId.orEmpty()}"
    }

internal fun decodeDeliveredSignals(text: String): Set<WorkoutSignal> =
    text.lineSequence()
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split('|', limit = 3)
            if (parts.size != 3) return@mapNotNull null
            val kind = SignalKind.entries.firstOrNull { it.name == parts[0] } ?: return@mapNotNull null
            val millis = parts[1].toLongOrNull() ?: return@mapNotNull null
            val at = try {
                Instant.fromEpochMilliseconds(millis)
            } catch (_: IllegalArgumentException) {
                return@mapNotNull null
            }
            val itemId = parts[2].ifEmpty { null }
            WorkoutSignal(kind = kind, itemId = itemId, at = at)
        }
        .toSet()
