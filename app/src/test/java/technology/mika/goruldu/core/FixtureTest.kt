package technology.mika.goruldu.core

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FixtureTest {

    private val fixtures = File("src/test/resources/fixtures")
    private val stopwords = Stopwords.parse(File("src/main/assets/stopwords.txt").readText())

    @Test
    fun everyFixtureMatchesTheReferenceOutput() {
        val inputs = fixtures.listFiles { file -> file.name.endsWith(".txt") }.orEmpty().sortedBy { it.name }
        assertEquals(
            listOf("android-en-us.txt", "ios-en-gb.txt", "ios-tr.txt", "lise-tayfa.txt", "not-a-chat.txt", "too-short.txt"),
            inputs.map { it.name },
        )
        for (input in inputs) {
            val expected = Json.parseToJsonElement(
                File(fixtures, input.name.removeSuffix(".txt") + ".expected.json").readText(),
            )
            val text = ChatParser.decode(input.readBytes())
            val result = ReportEngine.analyze(text, ChatTitle.fromFileName(input.name), stopwords)
            assertEquals("fixture ${input.name}", expected, ReportJson.toJsonElement(result))
        }
    }

    @Test
    fun negativeFixturesReportTheirErrorCodes() {
        assertEquals(ReportResult.Failure(ReportError.UNRECOGNIZED), analyze("not-a-chat.txt"))
        assertEquals(ReportResult.Failure(ReportError.TOO_SHORT), analyze("too-short.txt"))
    }

    @Test
    fun bundledSampleIsTheLiseTayfaFixture() {
        assertArrayEquals(
            File(fixtures, "lise-tayfa.txt").readBytes(),
            File("src/main/assets/lise-tayfa.txt").readBytes(),
        )
    }

    @Test
    fun reportSurvivesAJsonRoundTrip() {
        val result = analyze("ios-tr.txt")
        assertTrue(result is ReportResult.Success)
        val report = (result as ReportResult.Success).report
        val encoded = ReportJson.format.encodeToString(Report.serializer(), report)
        assertEquals(report, ReportJson.format.decodeFromString(Report.serializer(), encoded))
    }

    private fun analyze(name: String): ReportResult {
        val file = File(fixtures, name)
        return ReportEngine.analyze(ChatParser.decode(file.readBytes()), ChatTitle.fromFileName(name), stopwords)
    }
}
