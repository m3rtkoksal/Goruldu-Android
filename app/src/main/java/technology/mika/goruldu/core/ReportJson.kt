package technology.mika.goruldu.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The canonical JSON form of a report, identical to the Python reference output. */
object ReportJson {

    val format: Json = Json {
        encodeDefaults = true
        explicitNulls = true
        ignoreUnknownKeys = true
    }

    fun toJsonElement(result: ReportResult): JsonElement = when (result) {
        is ReportResult.Success -> format.encodeToJsonElement(Report.serializer(), result.report)
        is ReportResult.Failure -> JsonObject(mapOf("error" to JsonPrimitive(result.error.code)))
    }
}
