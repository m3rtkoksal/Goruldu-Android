package technology.mika.goruldu.core

import java.util.Locale

/** Chat title from an export file name. See "Sohbet adı" in KARNE-KURALLARI.md. */
object ChatTitle {

    private val EXTENSIONS = listOf(".txt", ".zip")
    private val PREFIXES = listOf("whatsapp chat with ", "whatsapp chat - ", "whatsapp sohbeti - ")
    private const val SUFFIX = " ile whatsapp sohbeti"
    const val INNER_CHAT_FILE = "_chat.txt"

    fun fromFileName(fileName: String): String {
        var name = fileName.substringAfterLast('/')
        for (extension in EXTENSIONS) {
            if (name.lowercase(Locale.ROOT).endsWith(extension)) {
                name = name.dropLast(extension.length)
            }
        }
        name = TextRules.strip(name)
        val low = name.lowercase(Locale.ROOT)
        for (prefix in PREFIXES) {
            if (low.startsWith(prefix)) return TextRules.strip(name.substring(prefix.length))
        }
        if (low.endsWith(SUFFIX)) return TextRules.strip(name.dropLast(SUFFIX.length))
        if (low == "_chat") return ""
        return name
    }

    /**
     * Title for an import: [outerName] is the picked or shared file, [innerName] the text file read
     * from inside it when it was a zip. A zip that holds `_chat.txt` is named after the zip itself.
     */
    fun forImport(outerName: String, innerName: String?): String {
        if (innerName == null) return fromFileName(outerName)
        val innerBase = innerName.substringAfterLast('/')
        if (innerBase.lowercase(Locale.ROOT) == INNER_CHAT_FILE) return fromFileName(outerName)
        return fromFileName(innerBase)
    }
}
