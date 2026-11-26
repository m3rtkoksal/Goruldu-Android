package technology.mika.goruldu.data.report

import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import technology.mika.goruldu.core.Report
import technology.mika.goruldu.di.ApplicationScope
import technology.mika.goruldu.di.IoDispatcher

sealed interface ReportsState {
    data object Loading : ReportsState
    data object Failed : ReportsState
    data class Loaded(val reports: List<SavedReport>, val unreadableCount: Int) : ReportsState
}

/** Saved reports, newest first. The single source of truth for the home, story and share screens. */
@Singleton
class ReportRepository @Inject constructor(
    private val store: ReportFileStore,
    @IoDispatcher private val io: CoroutineDispatcher,
    @ApplicationScope scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow<ReportsState>(ReportsState.Loading)
    val state: StateFlow<ReportsState> = _state.asStateFlow()

    init {
        scope.launch { reload() }
    }

    suspend fun reload() = mutex.withLock {
        _state.value = ReportsState.Loading
        _state.value = try {
            val loaded = withContext(io) { store.loadAll() }
            ReportsState.Loaded(loaded.reports, loaded.unreadableCount)
        } catch (_: IOException) {
            ReportsState.Failed
        }
    }

    /** Suspends until the first load has finished, then returns that state. */
    suspend fun awaitLoaded(): ReportsState = state.first { it !is ReportsState.Loading }

    fun observe(id: String): Flow<SavedReport?> =
        state.map { current -> (current as? ReportsState.Loaded)?.reports?.firstOrNull { it.id == id } }
            .distinctUntilChanged()

    @Throws(IOException::class)
    suspend fun save(report: Report): SavedReport = mutex.withLock {
        val saved = SavedReport(
            id = UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis(),
            report = report,
        )
        withContext(io) { store.write(saved) }
        update { reports -> listOf(saved) + reports }
        saved
    }

    @Throws(IOException::class)
    suspend fun saveRoasts(id: String, roasts: List<RoastLine>, source: String) = mutex.withLock {
        val current = (_state.value as? ReportsState.Loaded)?.reports?.firstOrNull { it.id == id }
            ?: return@withLock
        val updated = current.copy(roasts = roasts, roastSource = source, roastEdition = CURRENT_ROAST_EDITION)
        withContext(io) { store.write(updated) }
        update { reports -> reports.map { if (it.id == id) updated else it } }
    }

    @Throws(IOException::class)
    suspend fun delete(id: String) = mutex.withLock {
        withContext(io) { store.delete(id) }
        update { reports -> reports.filterNot { it.id == id } }
    }

    @Throws(IOException::class)
    suspend fun deleteAll() = mutex.withLock {
        try {
            withContext(io) { store.deleteAll() }
        } finally {
            val loaded = try {
                withContext(io) { store.loadAll() }
            } catch (_: IOException) {
                null
            }
            _state.value = if (loaded == null) {
                ReportsState.Failed
            } else {
                ReportsState.Loaded(loaded.reports, loaded.unreadableCount)
            }
        }
    }

    private fun update(change: (List<SavedReport>) -> List<SavedReport>) {
        val current = _state.value as? ReportsState.Loaded
        _state.value = ReportsState.Loaded(change(current?.reports.orEmpty()), current?.unreadableCount ?: 0)
    }
}
