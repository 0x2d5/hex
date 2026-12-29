package ly.anoma.hex.speech

import java.util.Locale
import ly.anoma.hex.keyboard.insertion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** East Asian dictation languages (日本語, 한국어), the Gboard-style Globe key language cycle, and My languages. */
class MultilingualAndGlobeTest {
    private fun options(spoken: DictationLanguage = DictationLanguage.English) =
        SpeechOptions(Style.Polished, spoken, clean = true, translate = false)

    @Test fun japaneseAndKoreanAreDictationLanguages() {
        assertEquals(DictationLanguage.Japanese, DictationLanguage.matching("ja"))
        assertEquals("ja", DictationLanguage.Japanese.code)
        assertEquals("日本語", DictationLanguage.Japanese.label)
        assertNull(DictationLanguage.Japanese.layout)
        assertNull(typingLayout(null, DictationLanguage.Japanese))
        assertEquals("日本語", swipeUnreadableIn(null, DictationLanguage.Japanese))

        assertEquals(DictationLanguage.Korean, DictationLanguage.matching("ko"))
        assertEquals("ko", DictationLanguage.Korean.code)
        assertEquals("한국어", DictationLanguage.Korean.label)
        assertEquals(Spoken.Korean, DictationLanguage.Korean.layout)
        assertNull(typingLayout(null, DictationLanguage.Korean))
        assertEquals("한국어", swipeUnreadableIn(null, DictationLanguage.Korean))

        // Automatic picks Japanese and Korean from system locales (or pinned Korean layout).
        assertEquals(DictationLanguage.Japanese, DictationLanguage.automatic(null, listOf("ja", "en")))
        assertEquals(DictationLanguage.Korean, DictationLanguage.automatic(null, listOf("ko", "en")))
        assertEquals(DictationLanguage.Korean, DictationLanguage.automatic(Spoken.Korean, listOf("en")))
        val jp = phoneLanguage(null, null, listOf(Locale.JAPANESE, Locale.US))
        assertEquals(DictationLanguage.Japanese, jp.spoken)
        assertEquals(listOf(DictationLanguage.English), jp.others)
    }

    @Test fun japaneseAndMixedCjkFormattingAndSpacing() {
        assertEquals("明日東京に行きます。", SpokenText.format("明日東京に行きます", options(DictationLanguage.Japanese)))
        assertEquals("明日東京に行きます", SpokenText.format("明日東京に行きます。", options(DictationLanguage.Japanese).copy(style = Style.Casual)))
        assertEquals("안녕하세요.", SpokenText.format("안녕하세요", options(DictationLanguage.Korean)))
        // CJK joins without spaces while Latin words next to CJK keep a space.
        assertEquals("明日", insertion("明日", 'は', null))
        assertEquals(" PR", insertion("PR", 'の', null))
        assertEquals(" review", insertion("review", '要', null))
    }

    @Test fun globeKeyCyclesPreferredLanguagesOrFallsBackToPhoneAndRecent() {
        val preferred = listOf(DictationLanguage.English, DictationLanguage.Chinese, DictationLanguage.Japanese)
        val cycle = DictationLanguage.globeCycle(DictationLanguage.English, listOf("en"), emptyList(), null, preferred)
        assertEquals(preferred, cycle)

        // From Automatic (null) currently resolving to English, first tap immediately moves to Chinese.
        assertEquals(DictationLanguage.Chinese, DictationLanguage.nextInCycle(null, DictationLanguage.English, cycle))
        assertEquals(DictationLanguage.Japanese, DictationLanguage.nextInCycle(DictationLanguage.Chinese, DictationLanguage.Chinese, cycle))
        assertEquals(DictationLanguage.English, DictationLanguage.nextInCycle(DictationLanguage.Japanese, DictationLanguage.Japanese, cycle))

        // Without explicit preferred languages, phone + recent languages form the toggle cycle.
        val derived = DictationLanguage.globeCycle(DictationLanguage.English, listOf("en", "zh"), listOf(DictationLanguage.Korean), null, emptyList())
        assertEquals(listOf(DictationLanguage.English, DictationLanguage.Chinese, DictationLanguage.Korean), derived)

        // With only one language available, nextInCycle returns null so the Globe tap opens the full Language menu.
        val single = DictationLanguage.globeCycle(DictationLanguage.English, listOf("en"), emptyList(), null, emptyList())
        assertEquals(listOf(DictationLanguage.English), single)
        assertNull(DictationLanguage.nextInCycle(null, DictationLanguage.English, single))
    }

    @Test fun myLanguagesPrioritizesAutomaticCandidates() {
        val preferred = listOf(DictationLanguage.Chinese, DictationLanguage.English, DictationLanguage.Japanese, DictationLanguage.Korean)
        // Whisper caps at 3, keeping keyboard's language first when present in preferred.
        assertEquals(listOf(DictationLanguage.English, DictationLanguage.Chinese, DictationLanguage.Japanese),
            DictationLanguage.candidates(DictationLanguage.English, listOf("en", "es"), DictationLanguage.German, preferred, limit = 3))

        // Globe cycle keeps both Simplified and Traditional Chinese, while Automatic deduplicates their shared "zh" Whisper code.
        val scripts = listOf(DictationLanguage.English, DictationLanguage.Chinese, DictationLanguage.ChineseTraditional, DictationLanguage.Japanese)
        assertEquals(scripts, DictationLanguage.globeCycle(DictationLanguage.English, listOf("en"), emptyList(), null, scripts))
        assertEquals(listOf(DictationLanguage.English, DictationLanguage.Chinese, DictationLanguage.Japanese),
            DictationLanguage.candidates(DictationLanguage.English, listOf("en"), null, scripts, limit = 3))
    }
}
