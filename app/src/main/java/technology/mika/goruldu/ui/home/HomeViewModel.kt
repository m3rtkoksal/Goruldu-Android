package technology.mika.goruldu.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import technology.mika.goruldu.BuildConfig
import technology.mika.goruldu.data.billing.BillingRepository
import technology.mika.goruldu.data.billing.EntitlementRepository
import technology.mika.goruldu.data.billing.RestoreResult
import technology.mika.goruldu.data.report.ReportRepository
import technology.mika.goruldu.data.report.ReportsState
import technology.mika.goruldu.data.report.SavedReport
import technology.mika.goruldu.data.settings.DeveloperSettings

sealed interface HomeContent {
    data object Loading : HomeContent
    data object Failed : HomeContent
    data class Reports(val reports: List<SavedReport>, val unreadableCount: Int) : HomeContent
}

enum class HomeNotice {
    RESTORE_ACTIVE,
    RESTORE_NOTHING,
    RESTORE_FAILED,
    DELETE_FAILED,
    DELETED_ALL,
    NOTHING_TO_DELETE,
    LINK_FAILED,
}

data class HomeUiState(
    val content: HomeContent = HomeContent.Loading,
    val premium: Boolean = false,
    val restoring: Boolean = false,
    val developerSwitchVisible: Boolean = false,
    val developerPremium: Boolean = false,
    val versionName: String = "",
    val notice: HomeNotice? = null,
)

private data class Transient(val restoring: Boolean = false, val notice: HomeNotice? = null)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val reports: ReportRepository,
    private val billing: BillingRepository,
    entitlement: EntitlementRepository,
    private val developerSettings: DeveloperSettings,
) : ViewModel() {

    private val transient = MutableStateFlow(Transient())

    val state: StateFlow<HomeUiState> = combine(
        reports.state,
        entitlement.isPremium,
        developerSettings.premiumOverride,
        transient,
    ) { reportsState, premium, developerPremium, transient ->
        HomeUiState(
            content = when (reportsState) {
                ReportsState.Loading -> HomeContent.Loading
                ReportsState.Failed -> HomeContent.Failed
                is ReportsState.Loaded -> HomeContent.Reports(reportsState.reports, reportsState.unreadableCount)
            },
            premium = premium,
            restoring = transient.restoring,
            developerSwitchVisible = developerSettings.available,
            developerPremium = developerPremium,
            versionName = BuildConfig.VERSION_NAME,
            notice = transient.notice,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        HomeUiState(developerSwitchVisible = developerSettings.available, versionName = BuildConfig.VERSION_NAME),
    )

    fun retryLoading() {
        viewModelScope.launch { reports.reload() }
    }

    fun delete(reportId: String) {
        viewModelScope.launch {
            try {
                reports.delete(reportId)
            } catch (_: IOException) {
                notify(HomeNotice.DELETE_FAILED)
            }
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            val current = reports.state.value as? ReportsState.Loaded
            if (current == null || (current.reports.isEmpty() && current.unreadableCount == 0)) {
                notify(HomeNotice.NOTHING_TO_DELETE)
                return@launch
            }
            try {
                reports.deleteAll()
                notify(HomeNotice.DELETED_ALL)
            } catch (_: IOException) {
                notify(HomeNotice.DELETE_FAILED)
            }
        }
    }

    fun restorePurchases() {
        if (transient.value.restoring) return
        transient.update { it.copy(restoring = true) }
        viewModelScope.launch {
            val notice = when (billing.restore()) {
                RestoreResult.ACTIVE -> HomeNotice.RESTORE_ACTIVE
                RestoreResult.NOTHING_TO_RESTORE -> HomeNotice.RESTORE_NOTHING
                RestoreResult.FAILED -> HomeNotice.RESTORE_FAILED
            }
            transient.update { it.copy(restoring = false, notice = notice) }
        }
    }

    fun setDeveloperPremium(enabled: Boolean) {
        developerSettings.setPremiumOverride(enabled)
    }

    fun onLinkFailed() = notify(HomeNotice.LINK_FAILED)

    fun onNoticeShown() {
        transient.update { it.copy(notice = null) }
    }

    private fun notify(notice: HomeNotice) {
        transient.update { it.copy(notice = notice) }
    }
}
