package technology.mika.goruldu.data.report

import java.io.File
import java.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * One JSON file per saved report in an app-private directory. Plain java.io, so it runs in JVM tests.
 * Callers pick the thread; nothing here switches dispatchers.
 */
class ReportFileStore(private val directory: File) {

    class Loaded(val reports: List<SavedReport>, val unreadableCount: Int)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Throws(IOException::class)
    fun loadAll(): Loaded {
        if (!directory.exists()) return Loaded(emptyList(), 0)
        val files = directory.listFiles { file -> file.isFile && file.name.endsWith(EXTENSION) }
            ?: throw IOException("report directory could not be listed")
        val reports = ArrayList<SavedReport>()
        var unreadable = 0
        for (file in files) {
            val report = try {
                json.decodeFromString(SavedReport.serializer(), file.readText())
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: IOException) {
                null
            }
            if (report == null) unreadable++ else reports.add(report)
        }
        return Loaded(reports.sortedByDescending { it.createdAt }, unreadable)
    }

    @Throws(IOException::class)
    fun write(report: SavedReport) {
        if (!directory.exists() && !directory.mkdirs()) throw IOException("report directory could not be created")
        val target = fileFor(report.id)
        val temporary = File(directory, target.name + TEMPORARY_SUFFIX)
        temporary.writeText(json.encodeToString(SavedReport.serializer(), report))
        if (!temporary.renameTo(target)) {
            temporary.delete()
            throw IOException("report file could not be replaced")
        }
    }

    @Throws(IOException::class)
    fun delete(id: String) {
        val file = fileFor(id)
        if (file.exists() && !file.delete()) throw IOException("report file could not be deleted")
    }

    @Throws(IOException::class)
    fun deleteAll() {
        if (!directory.exists()) return
        val files = directory.listFiles() ?: throw IOException("report directory could not be listed")
        var failed = false
        for (file in files) {
            if (file.isFile && !file.delete()) failed = true
        }
        if (failed) throw IOException("some report files could not be deleted")
    }

    private fun fileFor(id: String): File {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() || it == '-' }) { "invalid report id" }
        return File(directory, id + EXTENSION)
    }

    private companion object {
        const val EXTENSION = ".json"
        const val TEMPORARY_SUFFIX = ".tmp"
    }
}
