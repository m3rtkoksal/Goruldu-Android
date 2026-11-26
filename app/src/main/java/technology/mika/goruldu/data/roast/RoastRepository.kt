package technology.mika.goruldu.data.roast

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import technology.mika.goruldu.core.Report
import technology.mika.goruldu.data.ApiConfig
import technology.mika.goruldu.data.report.RoastLine

sealed interface RoastResult {
    data class Success(val lines: List<RoastLine>, val source: String) : RoastResult

    /** No backend address in this build. */
    data object NotConfigured : RoastResult

    /** The request never got an HTTP answer. */
    data object Unreachable : RoastResult

    data class HttpError(val code: Int) : RoastResult

    /** HTTP 200 with a body this app cannot use. */
    data object InvalidAnswer : RoastResult
}

@Singleton
class RoastRepository @Inject constructor(
    private val api: RoastApi,
    private val config: ApiConfig,
    @ApplicationContext private val context: Context,
) {
    suspend fun fetch(report: Report): RoastResult {
        if (!config.isConfigured) return RoastResult.NotConfigured
        val request = RoastRequestMapper.map(report, context.resources.configuration.locales[0].language)
        val url = config.baseUrl.trimEnd('/') + RoastApi.ROASTS_PATH
        return try {
            val response = api.roasts(url, config.appKey.ifBlank { null }, request)
            val body = response.body()
            when {
                !response.isSuccessful -> RoastResult.HttpError(response.code())
                body == null -> RoastResult.InvalidAnswer
                else -> {
                    val lines = body.roasts
                        .map { RoastLine(it.name.trim(), it.line.trim()) }
                        .filter { it.name.isNotEmpty() && it.line.isNotEmpty() }
                    if (lines.isEmpty()) RoastResult.InvalidAnswer else RoastResult.Success(lines, body.source)
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: SerializationException) {
            RoastResult.InvalidAnswer
        } catch (_: IllegalArgumentException) {
            RoastResult.InvalidAnswer
        } catch (_: IOException) {
            RoastResult.Unreachable
        }
    }
}
