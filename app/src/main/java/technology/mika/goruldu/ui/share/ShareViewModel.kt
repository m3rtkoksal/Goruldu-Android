package technology.mika.goruldu.ui.share

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.launch
import technology.mika.goruldu.data.report.ReportRepository
import technology.mika.goruldu.data.report.ReportsState
import technology.mika.goruldu.data.report.SavedReport
import technology.mika.goruldu.data.report.StoryCardType
import technology.mika.goruldu.data.share.ShareImageStore
import technology.mika.goruldu.ui.navigation.Routes

sealed interface ShareContent {
    data object Loading : ShareContent
    data object Missing : ShareContent
    data class Ready(val saved: SavedReport, val card: StoryCardType) : ShareContent
}

enum class ShareNotice { SAVED, SAVE_FAILED, PREPARE_FAILED, NO_APP }

data class ShareUiState(
    val content: ShareContent = ShareContent.Loading,
    val hideNames: Boolean = false,
    val working: Boolean = false,
    val notice: ShareNotice? = null,
    val shareUri: Uri? = null,
)

private data class ShareTransient(
    val hideNames: Boolean = false,
    val working: Boolean = false,
    val notice: ShareNotice? = null,
    val shareUri: Uri? = null,
    val shareNonce: Long = 0,
)

@HiltViewModel
class ShareViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    reports: ReportRepository,
    private val images: ShareImageStore,
) : ViewModel() {

    private val reportId = savedStateHandle.get<String>(Routes.ARG_REPORT_ID).orEmpty()
    private val card = savedStateHandle.get<String>(Routes.ARG_CARD)?.let { name ->
        StoryCardType.entries.firstOrNull { it.name == name }
    }
    private val transient = MutableStateFlow(ShareTransient())

    val canSaveToGallery: Boolean = images.canSaveToGallery

    val state: StateFlow<ShareUiState> = combine(reports.state, transient) { reportsState, transient ->
        val content = when (reportsState) {
            ReportsState.Loading -> ShareContent.Loading
            ReportsState.Failed -> ShareContent.Missing
            is ReportsState.Loaded -> {
                val saved = reportsState.reports.firstOrNull { it.id == reportId }
                val selected = card
                if (saved == null || selected == null) ShareContent.Missing else ShareContent.Ready(saved, selected)
            }
        }
        ShareUiState(content, transient.hideNames, transient.working, transient.notice, transient.shareUri)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShareUiState())

    fun setHideNames(hide: Boolean) {
        transient.value = transient.value.copy(hideNames = hide)
    }

    fun share(bitmap: Bitmap) {
        run(bitmap, ShareNotice.PREPARE_FAILED) { scaled ->
            val uri = images.writeForSharing(scaled)
            transient.value.copy(working = false, shareUri = uri, shareNonce = transient.value.shareNonce + 1)
        }
    }

    fun save(bitmap: Bitmap) {
        if (!images.canSaveToGallery) {
            transient.value = transient.value.copy(notice = ShareNotice.SAVE_FAILED)
            return
        }
        run(bitmap, ShareNotice.SAVE_FAILED) { scaled ->
            images.saveToGallery(scaled)
            transient.value.copy(working = false, notice = ShareNotice.SAVED)
        }
    }

    fun reportNoApp() {
        transient.value = transient.value.copy(notice = ShareNotice.NO_APP, shareUri = null)
    }

    fun noticeShown() {
        transient.value = transient.value.copy(notice = null)
    }

    fun shareConsumed() {
        transient.value = transient.value.copy(shareUri = null)
    }

    private fun run(bitmap: Bitmap, failure: ShareNotice, succeed: suspend (Bitmap) -> ShareTransient) {
        if (transient.value.working) return
        viewModelScope.launch {
            transient.value = transient.value.copy(working = true, notice = null, shareUri = null)
            try {
                transient.value = succeed(scale(bitmap))
            } catch (_: IOException) {
                transient.value = transient.value.copy(working = false, notice = failure)
            }
        }
    }

    private fun scale(bitmap: Bitmap): Bitmap {
        if (bitmap.width == TARGET_WIDTH && bitmap.height == TARGET_HEIGHT) return bitmap
        return Bitmap.createScaledBitmap(bitmap, TARGET_WIDTH, TARGET_HEIGHT, true)
    }

    private companion object {
        const val TARGET_WIDTH = 1080
        const val TARGET_HEIGHT = 1920
    }
}
