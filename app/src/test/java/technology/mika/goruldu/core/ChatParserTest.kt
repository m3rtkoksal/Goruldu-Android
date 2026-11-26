package technology.mika.goruldu.core

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatParserTest {

    @Test
    fun firstNumberOverTwelveMeansDayFirst() {
        val messages = ChatParser.parse("13/02/2026, 10:00 - Ali: selam\n01/03/2026, 10:00 - Veli: selam")
        assertEquals(LocalDateTime.of(2026, 2, 13, 10, 0), messages[0].time)
        assertEquals(LocalDateTime.of(2026, 3, 1, 10, 0), messages[1].time)
    }

    @Test
    fun secondNumberOverTwelveMeansMonthFirst() {
        val messages = ChatParser.parse("2/13/26, 9:05 PM - Ali: hi\n3/1/26, 12:00 AM - Veli: hi")
        assertEquals(LocalDateTime.of(2026, 2, 13, 21, 5), messages[0].time)
        assertEquals(LocalDateTime.of(2026, 3, 1, 0, 0), messages[1].time)
    }

    @Test
    fun ambiguousDatesPickTheOrderWithFewerBackwardJumps() {
        val monthFirst = ChatParser.parse(
            "1/5/26, 10:00 - Ali: a\n1/6/26, 10:00 - Veli: b\n2/1/26, 10:00 - Ali: c\n2/2/26, 10:00 - Veli: d",
        )
        assertEquals(LocalDateTime.of(2026, 1, 5, 10, 0), monthFirst[0].time)
        assertEquals(LocalDateTime.of(2026, 2, 1, 10, 0), monthFirst[2].time)

        val dayFirst = ChatParser.parse(
            "5/1/26, 10:00 - Ali: a\n6/1/26, 10:00 - Veli: b\n1/2/26, 10:00 - Ali: c\n2/2/26, 10:00 - Veli: d",
        )
        assertEquals(LocalDateTime.of(2026, 1, 5, 10, 0), dayFirst[0].time)
        assertEquals(LocalDateTime.of(2026, 2, 1, 10, 0), dayFirst[2].time)
    }

    @Test
    fun tiedAmbiguousDatesFallBackToDayFirst() {
        val messages = ChatParser.parse("3/4/26, 10:00 - Ali: a\n3/4/26, 11:00 - Veli: b")
        assertEquals(LocalDateTime.of(2026, 4, 3, 10, 0), messages[0].time)
    }

    @Test
    fun dayFirstDecisionRules() {
        assertTrue(ChatParser.decideDayFirst(listOf(1 to 2, 13 to 1)) { 0 })
        assertFalse(ChatParser.decideDayFirst(listOf(1 to 2, 1 to 13)) { 0 })
        assertTrue(ChatParser.decideDayFirst(listOf(13 to 14)) { 0 })
        assertTrue(ChatParser.decideDayFirst(listOf(1 to 2)) { 3 })
        assertTrue(ChatParser.decideDayFirst(listOf(1 to 2)) { dayFirst -> if (dayFirst) 1 else 2 })
        assertFalse(ChatParser.decideDayFirst(listOf(1 to 2)) { dayFirst -> if (dayFirst) 2 else 1 })
    }

    @Test
    fun continuationLinesSystemLinesAndInvalidDatesAreHandled() {
        val messages = ChatParser.parse(
            listOf(
                "[14.03.2026 10:00:00] Ali: ilk satır",
                "ikinci satır",
                "[14.03.2026 10:01:00] Grup adı değişti",
                "[31.02.2026 10:02:00] Veli: geçersiz tarih",
                "[14.03.2026 10:03:00] Veli: \u200EMesajlar uçtan uca şifrelidir",
                "[14.03.2026 10:04:00] Veli: <Medya dahil edilmedi>",
                "[14.03.2026 10:05:00] Veli: Bu mesaj silindi.",
                "[14.03.2026 10:06:00] Veli: tamam <Bu mesaj düzenlendi>",
            ).joinToString("\r\n"),
        )
        assertEquals(
            listOf("ilk satır\nikinci satır", "<Medya dahil edilmedi>", "Bu mesaj silindi.", "tamam"),
            messages.map { it.text },
        )
        assertEquals(
            listOf(MessageKind.TEXT, MessageKind.MEDIA, MessageKind.DELETED, MessageKind.TEXT),
            messages.map { it.kind },
        )
    }

    @Test
    fun textWithoutAnyHeaderIsUnrecognized() {
        val exception = assertThrows(ReportException::class.java) { ChatParser.parse("alışveriş listesi\nsüt") }
        assertEquals(ReportError.UNRECOGNIZED, exception.error)
    }
}
