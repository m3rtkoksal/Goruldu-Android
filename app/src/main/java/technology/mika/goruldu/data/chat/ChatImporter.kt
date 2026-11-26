package technology.mika.goruldu.data.chat

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import technology.mika.goruldu.R
import technology.mika.goruldu.core.ChatArchive
import technology.mika.goruldu.core.ChatFileMissingTextException
import technology.mika.goruldu.core.ChatFileTooLargeException
import technology.mika.goruldu.core.ChatTitle
import technology.mika.goruldu.core.Report
import technology.mika.goruldu.core.ReportEngine
import technology.mika.goruldu.core.ReportError
import technology.mika.goruldu.core.ReportResult
import technology.mika.goruldu.core.Stopwords
import technology.mika.goruldu.data.AppConfig
import technology.mika.goruldu.di.DefaultDispatcher

sealed interface ImportSource {
    /** The sample chat bundled with the app. */
    data object Sample : ImportSource

    /** A file picked in the system picker or shared from another app. */
    data class Document(val uri: Uri) : ImportSource
}

enum class ImportFailure { UNRECOGNIZED, TOO_SHORT, UNREADABLE, TOO_LARGE }

sealed interface ImportOutcome {
    data class Success(val report: Report) : ImportOutcome
    data class Failure(val reason: ImportFailure) : ImportOutcome
}

/**
 * Reads an export through a stream, computes the report on a background dispatcher and lets the
 * text go. The chat is never copied to storage.
 */
@Singleton
class ChatImporter @Inject constructor(
    @ApplicationContext private val context: Context,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    private val stopwords: Set<String> by lazy {
        context.assets.open(AppConfig.STOPWORDS_ASSET).use { input ->
            Stopwords.parse(input.readBytes().toString(Charsets.UTF_8))
        }
    }

    /** File name shown to the user, or null when the provider does not tell. */
    suspend fun displayName(source: ImportSource): String? = withContext(dispatcher) {
        when (source) {
            ImportSource.Sample -> null
            is ImportSource.Document -> queryDisplayName(source.uri)
        }
    }

    /** The chat export among files received from another app, or null when nothing was received. */
    suspend fun pickChatDocument(uris: List<Uri>): Uri? = withContext(dispatcher) {
        val files = uris.map { uri ->
            val mimeType = try {
                context.contentResolver.getType(uri)
            } catch (_: SecurityException) {
                null
            }
            IncomingFile(queryDisplayName(uri), mimeType)
        }
        uris.getOrNull(IncomingFiles.pick(files))
    }

    /** Chat title for [source] before the file is read; the final title comes with the report. */
    fun previewTitle(source: ImportSource, displayName: String?): String = when (source) {
        ImportSource.Sample -> AppConfig.SAMPLE_CHAT_TITLE
        is ImportSource.Document -> titleOrDefault(ChatTitle.fromFileName(displayName.orEmpty()))
    }

    suspend fun import(source: ImportSource, displayName: String?): ImportOutcome = withContext(dispatcher) {
        try {
            val file = open(source).use { input -> ChatArchive.read(input, AppConfig.MAX_IMPORT_BYTES) }
            val title = when (source) {
                ImportSource.Sample -> AppConfig.SAMPLE_CHAT_TITLE
                is ImportSource.Document -> titleOrDefault(ChatTitle.forImport(displayName.orEmpty(), file.innerName))
            }
            when (val result = ReportEngine.analyze(file.text, title, stopwords)) {
                is ReportResult.Success -> ImportOutcome.Success(result.report)
                is ReportResult.Failure -> ImportOutcome.Failure(
                    when (result.error) {
                        ReportError.UNRECOGNIZED -> ImportFailure.UNRECOGNIZED
                        ReportError.TOO_SHORT -> ImportFailure.TOO_SHORT
                    },
                )
            }
        } catch (_: ChatFileTooLargeException) {
            ImportOutcome.Failure(ImportFailure.TOO_LARGE)
        } catch (_: ChatFileMissingTextException) {
            ImportOutcome.Failure(ImportFailure.UNRECOGNIZED)
        } catch (_: ZipException) {
            ImportOutcome.Failure(ImportFailure.UNRECOGNIZED)
        } catch (_: IOException) {
            ImportOutcome.Failure(ImportFailure.UNREADABLE)
        } catch (_: SecurityException) {
            ImportOutcome.Failure(ImportFailure.UNREADABLE)
        } catch (_: OutOfMemoryError) {
            ImportOutcome.Failure(ImportFailure.TOO_LARGE)
        }
    }

    private fun titleOrDefault(title: String): String =
        title.ifBlank { context.getString(R.string.default_chat_title) }

    @Throws(IOException::class)
    private fun open(source: ImportSource): InputStream = when (source) {
        ImportSource.Sample -> context.assets.open(AppConfig.SAMPLE_CHAT_ASSET)
        is ImportSource.Document ->
            context.contentResolver.openInputStream(source.uri) ?: throw IOException("provider returned no stream")
    }

    private fun queryDisplayName(uri: Uri): String? {
        val fromProvider = try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
            }
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: UnsupportedOperationException) {
            null
        }
        return fromProvider?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/')
    }
}
