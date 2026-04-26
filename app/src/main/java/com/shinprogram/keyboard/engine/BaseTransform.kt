package com.shinprogram.keyboard.engine

/**
 * Telex / VNI base-vowel and consonant diacritic transforms.
 *
 * Each entry maps a 2-character trigger (last char + just-typed char) to the
 * single Unicode replacement character. Case is handled by trying both
 * lowercase and uppercase combinations.
 */
internal object BaseTransform {

    private data class Rule(val pair: String, val replacement: Char)

    private val TELEX: List<Rule> = listOf(
        Rule("aa", 'â'),
        Rule("aw", 'ă'),
        Rule("ee", 'ê'),
        Rule("oo", 'ô'),
        Rule("ow", 'ơ'),
        Rule("uw", 'ư'),
        Rule("dd", 'đ'),
        // Telex also commonly accepts:
        Rule("w",  'ư'),  // bare 'w' in middle of word becomes ư (Telex variant)
    )

    private val VNI: List<Rule> = listOf(
        Rule("a6", 'â'),
        Rule("a7", 'ă'),
        Rule("e6", 'ê'),
        Rule("o6", 'ô'),
        Rule("o7", 'ơ'),
        Rule("u7", 'ư'),
        Rule("d9", 'đ'),
        // Some VNI variants use d8 as well
        Rule("d8", 'đ'),
    )

    /**
     * Try to apply a base transform looking only at the last 1-2 chars of [buffer].
     *
     * Returns the new last-char (the replacement) if a transform was applied,
     * or null otherwise. The replacement is already written into the buffer
     * by this function.
     */
    fun applyAtTail(buffer: StringBuilder, mode: InputMode): Boolean {
        if (buffer.isEmpty()) return false
        val rules = when (mode) {
            InputMode.TELEX -> TELEX
            InputMode.VNI -> VNI
            InputMode.OFF -> return false
        }
        for (rule in rules) {
            if (rule.pair.length == 2) {
                if (buffer.length < 2) continue
                val last = buffer[buffer.length - 1]
                val prev = buffer[buffer.length - 2]
                if (matchesPair(prev, last, rule.pair)) {
                    val replacement = if (prev.isUpperCase()) rule.replacement.uppercaseChar() else rule.replacement
                    buffer.setLength(buffer.length - 2)
                    buffer.append(replacement)
                    return true
                }
            } else {
                // Single-char rule (only "w" today). Only fire if previous char is a consonant
                // and this 'w' is not part of a digraph match handled above. We skip this to
                // avoid being overly aggressive; users can rely on uw / ow.
            }
        }
        return false
    }

    private fun matchesPair(prev: Char, last: Char, pair: String): Boolean {
        return prev.lowercaseChar() == pair[0] && last.lowercaseChar() == pair[1]
    }

    /**
     * Returns true if [c] could potentially be a Vietnamese tone marker key
     * (it is a valid tone key in [mode]). Used by the engine to know whether
     * the just-typed key may have triggered a tone change.
     */
    fun isToneKey(c: Char, mode: InputMode): Boolean = when (mode) {
        InputMode.TELEX -> Tone.fromTelexKey(c) != null
        InputMode.VNI -> Tone.fromVniKey(c) != null
        InputMode.OFF -> false
    }

    fun decodeToneKey(c: Char, mode: InputMode): Tone? = when (mode) {
        InputMode.TELEX -> Tone.fromTelexKey(c)
        InputMode.VNI -> Tone.fromVniKey(c)
        InputMode.OFF -> null
    }
}
