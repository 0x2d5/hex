package ly.anoma.hex.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

/** 简体中文 & 繁體中文: both use Whisper's "zh", picked by Automatic on a Chinese phone instead of English,
 * with SpokenText converting script deterministically. No layout or typing model. */
class ChineseDictationTest {
    private fun format(text: String, style: Style, clean: Boolean = true,
                       language: DictationLanguage = DictationLanguage.Chinese) = SpokenText.format(text,
        SpeechOptions(style, language, clean = clean, translate = false, formatLists = true, spokenPunctuation = true))

    @Test fun chineseIsADictationLanguageWithoutALayout() {
        assertEquals(DictationLanguage.Chinese, DictationLanguage.matching("zh"))
        assertEquals(DictationLanguage.Chinese, DictationLanguage.matching("zh-CN"))
        assertEquals(DictationLanguage.Chinese, DictationLanguage.matching("zh-Hans"))
        assertEquals(DictationLanguage.ChineseTraditional, DictationLanguage.matching("zh-Hant"))
        assertEquals(DictationLanguage.ChineseTraditional, DictationLanguage.matching("zh-TW"))
        assertEquals(DictationLanguage.ChineseTraditional, DictationLanguage.matching("zh-HK"))
        assertEquals("zh", DictationLanguage.Chinese.code)
        assertEquals("zh", DictationLanguage.Chinese.whisperCode)
        assertEquals("简体中文", DictationLanguage.Chinese.label)
        assertEquals("zh-Hant", DictationLanguage.ChineseTraditional.code)
        assertEquals("zh", DictationLanguage.ChineseTraditional.whisperCode)
        assertEquals("繁體中文", DictationLanguage.ChineseTraditional.label)
        assertNull(DictationLanguage.Chinese.layout)
        assertNull(DictationLanguage.ChineseTraditional.layout)
        assertNull(typingLayout(null, DictationLanguage.Chinese))
        assertNull(typingLayout(null, DictationLanguage.ChineseTraditional))
        assertEquals("简体中文", swipeUnreadableIn(null, DictationLanguage.Chinese))
        assertEquals("繁體中文", swipeUnreadableIn(null, DictationLanguage.ChineseTraditional))
    }

    @Test fun automaticPicksChineseOnAChinesePhone() {
        assertEquals(DictationLanguage.Chinese, DictationLanguage.automatic(null, listOf("zh", "en")))
        assertEquals(DictationLanguage.ChineseTraditional, DictationLanguage.automatic(null, listOf("zh-TW", "en")))
        val phone = phoneLanguage(null, null, listOf(Locale.SIMPLIFIED_CHINESE, Locale.US))
        assertEquals(DictationLanguage.Chinese, phone.spoken)
        assertNull(phone.unsupported)
        assertEquals(listOf(DictationLanguage.English), phone.others)
        assertEquals(DictationLanguage.ChineseTraditional, phoneLanguage(null, null, listOf(Locale.TRADITIONAL_CHINESE)).spoken)
    }

    @Test fun chineseScriptConversionRoutesByChosenScript() {
        val calls = mutableListOf<Pair<String, Boolean>>()
        ChineseScript.converter = { text, traditional ->
            calls += text to traditional
            if (traditional) text.replace("开会", "開會") else text.replace("開會", "开会")
        }
        try {
            assertEquals("我明天去北京开会。", format("我明天去北京開會", Style.Polished, language = DictationLanguage.Chinese))
            assertEquals("我明天去北京開會。", format("我明天去北京开会", Style.Polished, language = DictationLanguage.ChineseTraditional))
            assertEquals("我明天去北京开会", format("我明天去北京開會", Style.Verbatim, language = DictationLanguage.Chinese))
            // Non-Chinese languages and Japanese kana bypass Chinese script conversion.
            assertEquals("今日は開會です。", SpokenText.format("今日は開會です",
                SpeechOptions(Style.Polished, DictationLanguage.Japanese, clean = true, translate = false)))
            assertEquals("Hello world.", SpokenText.format("hello world",
                SpeechOptions(Style.Polished, DictationLanguage.English, clean = true, translate = false)))
            assertEquals(listOf("我明天去北京開會" to false, "我明天去北京开会" to true, "我明天去北京開會" to false), calls)
        } finally {
            ChineseScript.converter = null
        }
    }

    @Test fun chineseTextKeepsItsWordsAndPunctuation() {
        assertEquals("我明天去北京开会。", format("我明天去北京开会", Style.Polished))
        assertEquals("你今天来吗？", format("你今天来吗？", Style.Polished))
        assertEquals("用iPhone发邮件。", format("用iPhone发邮件", Style.Polished))
        assertEquals("好的，明天见", format("好的，明天见。", Style.Casual))
        assertEquals("我明天去北京开会", format("我明天去北京开会", Style.Verbatim))
    }
}
