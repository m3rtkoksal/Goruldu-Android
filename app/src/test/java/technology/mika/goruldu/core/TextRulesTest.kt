package technology.mika.goruldu.core

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class TextRulesTest {

    @Test
    fun lowercaseFollowsTheTurkishRuleOnlyForTurkishChats() {
        assertEquals("ışık istanbul", TextRules.lower("IŞIK İSTANBUL", turkish = true))
        assertEquals("işik istanbul", TextRules.lower("IŞIK İSTANBUL", turkish = false))
        assertEquals("can't", TextRules.lower("CAN\u2019T", turkish = false))
    }

    @Test
    fun lowercaseDoesNotDependOnTheDefaultLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals("title", TextRules.lower("TITLE", turkish = false))
            assertEquals("X", ChatTitle.fromFileName("WHATSAPP CHAT WITH X.TXT"))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun tokensSkipLinksAndSplitOnNonLetters() {
        assertEquals(
            listOf("bak", "şuna", "çok", "iyi", "değil", "mi"),
            TextRules.tokens("bak şuna https://example.com/a-b www.site.com çok-iyi\tdeğil\nmi?"),
        )
        assertEquals(listOf("a", "b"), TextRules.tokens("a1b 😂 123"))
    }

    @Test
    fun roundDivRoundsHalfUp() {
        assertEquals(1, ReportEngine.roundDiv(1, 2))
        assertEquals(0, ReportEngine.roundDiv(49, 100))
        assertEquals(41, ReportEngine.roundDiv(12 * 100, 29))
        assertEquals(3, ReportEngine.roundDiv(5, 2))
    }
}
