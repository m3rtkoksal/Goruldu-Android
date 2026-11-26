package technology.mika.goruldu.ui.navigation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import technology.mika.goruldu.data.chat.ChatImporter
import technology.mika.goruldu.data.chat.ImportSource
import technology.mika.goruldu.data.report.ReportRepository
import technology.mika.goruldu.data.report.ReportsState

sealed interface StartState {
    data object Loading : StartState

    /** [hasReports] decides whether the app opens on Home or on Welcome. */
    data class Ready(val hasReports: Boolean) : StartState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val reports: ReportRepository,
    private val importer: ChatImporter,
) : ViewModel() {

    private val _start = MutableStateFlow<StartState>(StartState.Loading)
    val start: StateFlow<StartState> = _start.asStateFlow()

    private val _pendingImport = MutableStateFlow<ImportSource.Document?>(null)

    /** A chat file received from another app that still has to be opened in the import screen. */
    val pendingImport: StateFlow<ImportSource.Document?> = _pendingImport.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = reports.awaitLoaded()
            _start.value = StartState.Ready(
                hasReports = loaded !is ReportsState.Loaded || loaded.reports.isNotEmpty() || loaded.unreadableCount > 0,
            )
        }
    }

    fun onFilesReceived(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _pendingImport.value = importer.pickChatDocument(uris)?.let(ImportSource::Document)
        }
    }

    fun onPendingImportOpened() {
        _pendingImport.value = null
    }
}
