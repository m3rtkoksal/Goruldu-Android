package technology.mika.goruldu.data.chat

import java.util.Locale

/** What is known about one file handed over by a share or "open with" intent. */
data class IncomingFile(val name: String?, val mimeType: String?)

object IncomingFiles {

    private val CHAT_EXTENSIONS = listOf(".txt", ".zip")
    private val CHAT_MIME_TYPES = setOf("text/plain", "application/zip", "application/x-zip-compressed")

    /**
     * Index of the file to import when several arrive together (WhatsApp sends the chat text along
     * with media): first by .txt / .zip name, then by MIME type, else the first file. -1 when empty.
     */
    fun pick(files: List<IncomingFile>): Int {
        if (files.isEmpty()) return -1
        val byName = files.indexOfFirst { file ->
            val name = file.name?.lowercase(Locale.ROOT).orEmpty()
            CHAT_EXTENSIONS.any { name.endsWith(it) }
        }
        if (byName >= 0) return byName
        val byType = files.indexOfFirst { it.mimeType?.lowercase(Locale.ROOT) in CHAT_MIME_TYPES }
        return if (byType >= 0) byType else 0
    }
}
