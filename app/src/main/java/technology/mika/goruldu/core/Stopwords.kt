package technology.mika.goruldu.core

object Stopwords {

    /** One word per line; blank lines are ignored. */
    fun parse(text: String): Set<String> =
        text.split('\n').map(TextRules::strip).filter { it.isNotEmpty() }.toSet()
}
