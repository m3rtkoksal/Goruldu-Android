package technology.mika.goruldu.core

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

/** Text of an export file, plus the name of the inner file when it came out of a zip. */
class ChatFile(val text: String, val innerName: String?)

class ChatFileTooLargeException : IOException("chat file is larger than the allowed size")

class ChatFileMissingTextException : IOException("zip archive has no .txt file")

/**
 * Reads a `.txt` export or a `.zip` that holds one. In a zip `_chat.txt` wins, otherwise the first
 * `.txt` entry is used. Reading stops with [ChatFileTooLargeException] past [maxBytes].
 */
object ChatArchive {

    private const val BUFFER_SIZE = 64 * 1024

    @Throws(IOException::class)
    fun read(input: InputStream, maxBytes: Long): ChatFile {
        val bytes = readLimited(input, maxBytes)
        if (!isZip(bytes)) return ChatFile(ChatParser.decode(bytes), null)

        var firstText: Pair<String, ByteArray>? = null
        ZipInputStream(bytes.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                val baseName = entry.name.substringAfterLast('/')
                val lowerName = baseName.lowercase(Locale.ROOT)
                if (lowerName == ChatTitle.INNER_CHAT_FILE) {
                    return ChatFile(ChatParser.decode(readLimited(zip, maxBytes)), entry.name)
                }
                if (firstText == null && lowerName.endsWith(".txt")) {
                    firstText = entry.name to readLimited(zip, maxBytes)
                }
            }
        }
        val found = firstText ?: throw ChatFileMissingTextException()
        return ChatFile(ChatParser.decode(found.second), found.first)
    }

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 'P'.code.toByte() &&
            bytes[1] == 'K'.code.toByte() &&
            bytes[2] == 3.toByte() &&
            bytes[3] == 4.toByte()

    private fun readLimited(input: InputStream, maxBytes: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw ChatFileTooLargeException()
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
