package technology.mika.goruldu.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatTitleTest {

    @Test
    fun ruleTableFromKarneKurallari() {
        assertEquals("X", ChatTitle.fromFileName("WhatsApp Chat with X.txt"))
        assertEquals("X", ChatTitle.fromFileName("WhatsApp Chat - X.zip"))
        assertEquals("X", ChatTitle.fromFileName("WhatsApp Sohbeti - X.txt"))
        assertEquals("X", ChatTitle.fromFileName("X ile WhatsApp Sohbeti.txt"))
        assertEquals("", ChatTitle.fromFileName("_chat.txt"))
        assertEquals("tatil planı", ChatTitle.fromFileName("tatil planı.txt"))
    }

    @Test
    fun matchingIgnoresCaseAndKeepsTheOriginalSpelling() {
        assertEquals("Ev Arkadaşları", ChatTitle.fromFileName("whatsapp chat - Ev Arkadaşları.TXT"))
        assertEquals("Lise Tayfa", ChatTitle.fromFileName("WHATSAPP CHAT WITH Lise Tayfa.zip"))
        assertEquals("İpek", ChatTitle.fromFileName("WhatsApp Chat with İpek.txt"))
        assertEquals("Selin", ChatTitle.fromFileName("Selin ile whatsapp sohbeti.ZIP"))
    }

    @Test
    fun extensionsDirectoriesAndSpacesAreRemoved() {
        assertEquals("Aile", ChatTitle.fromFileName("/storage/emulated/0/Download/WhatsApp Chat - Aile .txt"))
        assertEquals("Aile", ChatTitle.fromFileName("  Aile  .txt"))
        assertEquals("notlar", ChatTitle.fromFileName("notlar.zip.txt"))
        assertEquals("notlar.txt", ChatTitle.fromFileName("notlar.txt.zip"))
        assertEquals("", ChatTitle.fromFileName("_CHAT.txt"))
        assertEquals("WhatsApp Chat -", ChatTitle.fromFileName("WhatsApp Chat - .txt"))
    }

    @Test
    fun zipWithInnerChatFileIsNamedAfterTheZip() {
        assertEquals("Ev Arkadaşları", ChatTitle.forImport("WhatsApp Chat - Ev Arkadaşları.zip", "_chat.txt"))
        assertEquals("Lise Tayfa", ChatTitle.forImport("export.zip", "WhatsApp Chat with Lise Tayfa.txt"))
        assertEquals("Lise Tayfa", ChatTitle.forImport("export.zip", "folder/WhatsApp Chat with Lise Tayfa.txt"))
        assertEquals("", ChatTitle.forImport("_chat.zip", "_chat.txt"))
        assertEquals("Aile", ChatTitle.forImport("WhatsApp Sohbeti - Aile.txt", null))
    }
}
