package technology.mika.goruldu.ui.story

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import technology.mika.goruldu.data.billing.EntitlementRepository
import technology.mika.goruldu.data.report.CURRENT_ROAST_EDITION
import technology.mika.goruldu.data.report.ReportRepository
import technology.mika.goruldu.data.report.ReportsState
import technology.mika.goruldu.data.report.RoastLine
import technology.mika.goruldu.data.report.SavedReport
import technology.mika.goruldu.data.roast.RoastRepository
import technology.mika.goruldu.data.roast.RoastResult
import technology.mika.goruldu.ui.navigation.Routes

enum class RoastProblem { NOT_CONFIGURED, NETWORK, RATE_LIMITED, SERVER, INVALID }

sealed interface RoastState {
    data object Loading : RoastState
    data class Ready(val lines: List<RoastLine>) : RoastState
    data class Failed(val problem: RoastProblem, val httpCode: Int? = null) : RoastState
}

sealed interface StoryContent {
    data object Loading : StoryContent
    data object StorageFailed : StoryContent
    data object Missing : StoryContent
    data class Open(val saved: SavedReport, val premium: Boolean, val roast: RoastState) : StoryContent
}

@HiltViewModel
class StoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reports: ReportRepository,
    private val roasts: RoastRepository,
    entitlement: EntitlementRepository,
) : ViewModel() {

    private val reportId: String = savedStateHandle.get<String>(Routes.ARG_REPORT_ID).orEmpty()
    private val roast = MutableStateFlow<RoastState>(RoastState.Loading)
    private var fetchJobRunning = false

    val content: StateFlow<StoryContent> = combine(
        reports.state,
        entitlement.isPremium,
        roast,
    ) { reportsState, premium, roastState ->
        when (reportsState) {
            ReportsState.Loading -> StoryContent.Loading
            ReportsState.Failed -> StoryContent.StorageFailed
            is ReportsState.Loaded -> {
                val saved = reportsState.reports.firstOrNull { it.id == reportId }
                if (saved == null) {
                    StoryContent.Missing
                } else {
                    StoryContent.Open(saved, premium, roastFor(saved, roastState))
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StoryContent.Loading)

    init {
        viewModelScope.launch {
            reports.observe(reportId).collect { saved ->
                val lines = saved?.roasts
                if (saved != null && lines != null && saved.roastEdition == CURRENT_ROAST_EDITION) {
                    roast.value = RoastState.Ready(lines)
                } else if (saved != null) {
                    fetch(saved, force = saved.roasts != null)
                }
            }
        }
    }

    fun retryRoast() {
        val open = content.value as? StoryContent.Open ?: return
        fetch(open.saved, force = true)
    }

    private fun roastFor(saved: SavedReport, current: RoastState): RoastState {
        val stored = saved.roasts
        return if (stored != null) RoastState.Ready(stored) else current
    }

    private fun fetch(saved: SavedReport, force: Boolean = false) {
        if (fetchJobRunning && !force) return
        if (saved.roasts != null && saved.roastEdition == CURRENT_ROAST_EDITION && !force) return
        fetchJobRunning = true
        viewModelScope.launch {
            roast.value = RoastState.Loading
            val result = try {
                roasts.fetch(saved.report)
            } catch (cancelled: CancellationException) {
                fetchJobRunning = false
                throw cancelled
            }
            when (result) {
                is RoastResult.Success -> {
                    try {
                        reports.saveRoasts(saved.id, result.lines, result.source)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: IOException) {
                        roast.value = RoastState.Ready(result.lines)
                    }
                }
                RoastResult.NotConfigured -> roast.value = RoastState.Failed(RoastProblem.NOT_CONFIGURED)
                RoastResult.Unreachable -> roast.value = RoastState.Failed(RoastProblem.NETWORK)
                is RoastResult.HttpError -> roast.value = RoastState.Failed(
                    if (result.code == HTTP_TOO_MANY) RoastProblem.RATE_LIMITED else RoastProblem.SERVER,
                    result.code,
                )
                RoastResult.InvalidAnswer -> roast.value = RoastState.Failed(RoastProblem.INVALID)
            }
            fetchJobRunning = false
        }
    }

    private companion object {
        const val HTTP_TOO_MANY = 429
    }
}
