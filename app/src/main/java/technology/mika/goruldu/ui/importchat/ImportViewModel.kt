package technology.mika.goruldu.ui.importchat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import technology.mika.goruldu.data.chat.ChatImporter
import technology.mika.goruldu.data.chat.ImportFailure
import technology.mika.goruldu.data.chat.ImportOutcome
import technology.mika.goruldu.data.chat.ImportSource
import technology.mika.goruldu.data.report.ReportRepository
import technology.mika.goruldu.ui.navigation.Routes

/** Why the import screen is showing an error instead of the guide. */
enum class ImportProblem {
    UNRECOGNIZED,
    TOO_SHORT,
    UNREADABLE,
    TOO_LARGE,
    SAVE_FAILED,
    NO_PICKER,
}

sealed interface ImportPhase {
    data object Guide : ImportPhase

    /** [title] is the chat name guessed from the file name, shown while the file is read. */
    data class Analyzing(val title: String) : ImportPhase

    data class Failed(val problem: ImportProblem, val fileName: String?) : ImportPhase

    data class Ready(val reportId: String) : ImportPhase
}

@HiltViewModel
class ImportViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val importer: ChatImporter,
    private val reports: ReportRepository,
) : ViewModel() {

    private val launchedWith = Routes.importSource(savedStateHandle.get<String>(Routes.ARG_SOURCE))

    private val _phase = MutableStateFlow<ImportPhase>(ImportPhase.Guide)
    val phase: StateFlow<ImportPhase> = _phase.asStateFlow()

    private var job: Job? = null

    init {
        val source = launchedWith
        if (source != null) start(source)
    }

    fun start(source: ImportSource) {
        job?.cancel()
        job = viewModelScope.launch {
            val startedAt = System.nanoTime()
            val fileName = importer.displayName(source)
            _phase.value = ImportPhase.Analyzing(importer.previewTitle(source, fileName))
            val outcome = try {
                importer.import(source, fileName)
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
            holdOpen(startedAt)
            _phase.value = when (outcome) {
                is ImportOutcome.Failure -> ImportPhase.Failed(outcome.reason.toProblem(), fileName)
                is ImportOutcome.Success -> try {
                    ImportPhase.Ready(reports.save(outcome.report).id)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: IOException) {
                    ImportPhase.Failed(ImportProblem.SAVE_FAILED, fileName)
                }
            }
        }
    }

    fun showGuide() {
        job?.cancel()
        _phase.value = ImportPhase.Guide
    }

    fun reportPickerMissing() {
        _phase.value = ImportPhase.Failed(ImportProblem.NO_PICKER, null)
    }

    private suspend fun holdOpen(startedAt: Long) {
        val elapsedMillis = (System.nanoTime() - startedAt) / NANOS_PER_MILLI
        val remaining = MIN_VISIBLE_MILLIS - elapsedMillis
        if (remaining > 0) delay(remaining)
    }

    private fun ImportFailure.toProblem(): ImportProblem = when (this) {
        ImportFailure.UNRECOGNIZED -> ImportProblem.UNRECOGNIZED
        ImportFailure.TOO_SHORT -> ImportProblem.TOO_SHORT
        ImportFailure.UNREADABLE -> ImportProblem.UNREADABLE
        ImportFailure.TOO_LARGE -> ImportProblem.TOO_LARGE
    }

    private companion object {
        const val MIN_VISIBLE_MILLIS = 1_800L
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
