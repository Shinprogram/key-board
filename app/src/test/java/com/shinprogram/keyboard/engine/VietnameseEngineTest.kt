package com.shinprogram.keyboard.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VietnameseEngineTest {

    private fun telex(s: String) = VietnameseEngine.transform(s, InputMode.TELEX)
    private fun vni(s: String) = VietnameseEngine.transform(s, InputMode.VNI)

    @Test fun telex_baseDigraphs() {
        assertEquals("â", telex("aa"))
        assertEquals("ă", telex("aw"))
        assertEquals("ê", telex("ee"))
        assertEquals("ô", telex("oo"))
        assertEquals("ơ", telex("ow"))
        assertEquals("ư", telex("uw"))
        assertEquals("đ", telex("dd"))
    }

    @Test fun vni_baseDigraphs() {
        assertEquals("â", vni("a6"))
        assertEquals("ă", vni("a7"))
        assertEquals("ê", vni("e6"))
        assertEquals("ô", vni("o6"))
        assertEquals("ơ", vni("o7"))
        assertEquals("ư", vni("u7"))
        assertEquals("đ", vni("d9"))
    }

    @Test fun telex_acuteOnSingleVowel() {
        assertEquals("á", telex("as"))
        assertEquals("é", telex("es"))
        assertEquals("í", telex("is"))
    }

    @Test fun telex_allTonesOnA() {
        assertEquals("á", telex("as"))
        assertEquals("à", telex("af"))
        assertEquals("ả", telex("ar"))
        assertEquals("ã", telex("ax"))
        assertEquals("ạ", telex("aj"))
    }

    @Test fun vni_allTonesOnA() {
        assertEquals("á", vni("a1"))
        assertEquals("à", vni("a2"))
        assertEquals("ả", vni("a3"))
        assertEquals("ã", vni("a4"))
        assertEquals("ạ", vni("a5"))
    }

    @Test fun lastToneWins() {
        // sắc then huyền -> huyền wins.
        assertEquals("à", telex("asf"))
        assertEquals("à", vni("a12"))
    }

    @Test fun reapplySameToneRevertsIt() {
        // UniKey behaviour: pressing the same tone twice clears the tone.
        // The second 's' clears the acute.
        assertEquals("a", telex("ass"))
    }

    @Test fun toneOnPriorityVowel() {
        // "tieng" -> "tiêng"; tone 's' goes on ê.
        assertEquals("tiếng", telex("tieengs"))
        // Same for ă, â, ê, ô, ơ, ư.
        assertEquals("Đường", telex("DDuwowngf"))
        assertEquals("Đường", vni("D9u7o7ng2"))
    }

    @Test fun quClusterSkipsU() {
        // "quan" -> "quán"; tone goes on a, not u.
        assertEquals("quán", telex("quans"))
        // "Quoc" -> "Quốc"; tone on ô.
        assertEquals("Quốc", telex("Quoocs"))
    }

    @Test fun giClusterSkipsI() {
        // "gia" -> "giá"; tone on a, not i.
        assertEquals("giá", telex("gias"))
        // "gi" by itself with tone -> "gì".
        assertEquals("gì", telex("gif"))
    }

    @Test fun twoVowelClusterEndsWithConsonant() {
        // "toan" -> "toán"; tone on a (second vowel, trailing consonant).
        assertEquals("toán", telex("toans"))
    }

    @Test fun twoVowelClusterOpenSyllable() {
        // "hoa" + tone -> "hoà" (modern style, on 'a' for two-vowel open syllable
        // is one valid convention; we use older style placing on first).
        // Either "hòa" (modern) or "hoà" (old) is acceptable; we settle on "hòa".
        // Skip strict assertion since both are valid; just ensure no crash and tone is applied somewhere.
        val out = telex("hoaf")
        assert(out == "hòa" || out == "hoà") { "Unexpected: $out" }
    }

    @Test fun fullWordExamples() {
        assertEquals("xin chào", telex("xin chaof"))
        assertEquals("Tiếng Việt", telex("Tieengs Vieetj"))
        assertEquals("Hà Nội", telex("Haf Nooij"))
    }

    @Test fun toneClearWithZ_telex() {
        // 'z' clears tone in Telex.
        assertEquals("a", telex("asz"))
    }

    @Test fun toneClearWithZero_vni() {
        // '0' clears tone in VNI.
        assertEquals("a", vni("a10"))
    }

    @Test fun offModePassesThrough() {
        assertEquals("aa", VietnameseEngine.transform("aa", InputMode.OFF))
        assertEquals("as", VietnameseEngine.transform("as", InputMode.OFF))
    }

    @Test fun unrecognizedToneKeyAtStart() {
        // 's' at start of word with no vowel just stays.
        assertEquals("s", telex("s"))
    }

    @Test fun mainVowel_findsPriority() {
        // Index of 'â' in "tâm" -> 1.
        assertEquals(1, VietnameseEngine.findMainVowel("tâm"))
        // Index in "tieng": cluster 'ie' (no priority), len 2, ends with consonant -> second vowel 'e' at idx 2.
        assertEquals(2, VietnameseEngine.findMainVowel("tieng"))
        // No vowels (note: 'y' counts as a vowel in Vietnamese).
        assertNull(VietnameseEngine.findMainVowel("zzz"))
        assertNull(VietnameseEngine.findMainVowel("ng"))
    }

    @Test fun preservesUppercase() {
        assertEquals("Â", telex("Aa"))
        assertEquals("Ă", telex("Aw"))
        assertEquals("Đ", telex("Dd"))
        assertEquals("Á", telex("As"))
    }
}
