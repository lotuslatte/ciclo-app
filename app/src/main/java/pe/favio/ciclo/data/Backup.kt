package pe.favio.ciclo.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate

/** Export file. Never contains the PIN. */
@Serializable
data class Backup(
    val format: String = FORMAT,
    val version: Int = 1,
    val exportedAt: String,
    val periods: List<Period>,
    val logs: Map<String, DayLog>,
    val defaultCycle: Int,
    val defaultPeriod: Int,
    /** Added in 1.5; older backups have none and leave this phone's method as it is. */
    val contraception: String? = null,
) {
    companion object {
        const val FORMAT = "ciclo-respaldo"
    }
}

object BackupCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(data: AppData, exportedAt: String): String = json.encodeToString(
        Backup.serializer(),
        Backup(
            exportedAt = exportedAt,
            periods = data.periods,
            logs = data.logs,
            defaultCycle = data.settings.defaultCycle,
            defaultPeriod = data.settings.defaultPeriod,
            contraception = data.settings.contraception,
        ),
    )

    /** Far above any real backup (ten years of daily notes stay under 2 MB). */
    const val MAX_BYTES = 8 * 1024 * 1024

    /**
     * Reads a file the user picked, refusing anything too large to be a backup so that a wrong
     * pick cannot exhaust memory. Throws [IllegalArgumentException] in that case.
     */
    fun readText(input: InputStream, maxBytes: Int = MAX_BYTES): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            require(out.size() <= maxBytes) { "El archivo es demasiado grande para ser un respaldo de Ciclo" }
        }
        return out.toByteArray().decodeToString()
    }

    /** Throws [IllegalArgumentException] when the text is not a valid backup. */
    fun decode(text: String): Backup {
        val b = try {
            json.decodeFromString(Backup.serializer(), text)
        } catch (e: Exception) {
            throw IllegalArgumentException("El archivo no es un respaldo de Ciclo", e)
        }
        require(b.format == Backup.FORMAT) { "El archivo no es un respaldo de Ciclo" }
        try {
            b.periods.forEach { p -> LocalDate.parse(p.start); p.end?.let(LocalDate::parse) }
            b.logs.keys.forEach(LocalDate::parse)
        } catch (e: Exception) {
            throw IllegalArgumentException("El respaldo tiene fechas inválidas", e)
        }
        return b
    }

    /**
     * Replaces records and cycle defaults; keeps this phone's reminders and PIN. Out-of-range
     * values in the file are brought into range.
     */
    fun restore(current: AppData, b: Backup): AppData {
        val restored = current.copy(
            periods = b.periods,
            logs = b.logs,
            settings = current.settings.copy(
                defaultCycle = b.defaultCycle,
                defaultPeriod = b.defaultPeriod,
                contraception = b.contraception ?: current.settings.contraception,
            ),
        )
        return restored.sanitizedOrNull() ?: current
    }
}
