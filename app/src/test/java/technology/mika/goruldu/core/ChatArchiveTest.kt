package technology.mika.goruldu.core

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatArchiveTest {

    private val limit = 50L * 1024 * 1024
    private val fixture = File("src/test/resources/fixtures/ios-tr.txt")
    private val stopwords = Stopwords.parse(File("src/main/assets/stopwords.txt").readText())

    @Test
    fun plainTextIsDecodedWithoutTheByteOrderMark() {
        val file = ChatArchive.read(fixture.inputStream(), limit)
        assertNull(file.innerName)
        assertTrue(file.text.startsWith("[02.03.2026"))
    }

    @Test
    fun zipWithChatFileGivesTheSameReportAsThePlainFile() {
        val archive = zip("notes/readme.txt" to "hello".toByteArray(), "_chat.txt" to fixture.readBytes())
        val file = ChatArchive.read(archive.inputStream(), limit)
        assertEquals("_chat.txt", file.innerName)

        val title = ChatTitle.forImport("WhatsApp Chat - Ev Arkadaşları.zip", file.innerName)
        assertEquals("Ev Arkadaşları", title)

        val fromZip = ReportEngine.analyze(file.text, title, stopwords)
        val fromText = ReportEngine.analyze(ChatParser.decode(fixture.readBytes()), title, stopwords)
        assertTrue(fromZip is ReportResult.Success)
        assertEquals(fromText, fromZip)
    }

    @Test
    fun zipWithoutChatFileUsesTheFirstTextEntry() {
        val archive = zip(
            "photo.jpg" to byteArrayOf(1, 2, 3),
            "WhatsApp Chat with Lise Tayfa.txt" to "first".toByteArray(),
            "other.txt" to "second".toByteArray(),
        )
        val file = ChatArchive.read(archive.inputStream(), limit)
        assertEquals("WhatsApp Chat with Lise Tayfa.txt", file.innerName)
        assertEquals("first", file.text)
    }

    @Test
    fun zipWithoutAnyTextEntryIsRejected() {
        val archive = zip("photo.jpg" to byteArrayOf(1, 2, 3))
        assertThrows(ChatFileMissingTextException::class.java) {
            ChatArchive.read(archive.inputStream(), limit)
        }
    }

    @Test
    fun inputsOverTheLimitAreRejected() {
        assertThrows(ChatFileTooLargeException::class.java) {
            ChatArchive.read(ByteArray(2048).inputStream(), 1024)
        }
        val archive = zip("_chat.txt" to ByteArray(64 * 1024))
        assertTrue(archive.size < 1024)
        assertThrows(ChatFileTooLargeException::class.java) {
            ChatArchive.read(archive.inputStream(), 1024)
        }
    }

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
