package technology.mika.goruldu.ui.navigation

import android.net.Uri
import technology.mika.goruldu.data.chat.ImportSource
import technology.mika.goruldu.data.report.StoryCardType

object Routes {
    const val ARG_SOURCE = "source"
    const val ARG_REPORT_ID = "reportId"
    const val ARG_CARD = "card"
    private const val SOURCE_SAMPLE = "sample"

    const val WELCOME = "welcome"
    const val HOME = "home"
    const val IMPORT = "import?$ARG_SOURCE={$ARG_SOURCE}"
    const val STORY = "story/{$ARG_REPORT_ID}"
    const val PAYWALL = "paywall"
    const val SHARE = "share/{$ARG_REPORT_ID}/{$ARG_CARD}"

    fun import(source: ImportSource? = null): String = when (source) {
        null -> "import"
        ImportSource.Sample -> "import?$ARG_SOURCE=$SOURCE_SAMPLE"
        is ImportSource.Document -> "import?$ARG_SOURCE=" + Uri.encode(source.uri.toString())
    }

    fun story(reportId: String): String = "story/" + Uri.encode(reportId)

    fun share(reportId: String, card: StoryCardType): String = "share/" + Uri.encode(reportId) + "/" + card.name

    /** Reads the `source` argument of the import route back. Null means "show the guide". */
    fun importSource(argument: String?): ImportSource? = when {
        argument.isNullOrEmpty() -> null
        argument == SOURCE_SAMPLE -> ImportSource.Sample
        else -> ImportSource.Document(Uri.parse(argument))
    }
}
