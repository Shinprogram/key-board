package com.shinprogram.keyboard.engine

/**
 * Vietnamese tone placement.
 *
 * Algorithm (simplified, modern style guide):
 *
 *  1. Find the maximal vowel cluster in [word].
 *  2. Skip "qu" and "gi" prefixes when locating the cluster's start.
 *  3. If the cluster contains any of {ă, â, ê, ô, ơ, ư} place the tone there.
 *  4. Otherwise:
 *      - cluster len 1 -> on that vowel
 *      - cluster len 2 -> on the second vowel if word ends with consonant,
 *                        otherwise on the first
 *      - cluster len >= 3 -> on the second-to-last vowel
 *  5. Replace the existing tone on that vowel with [tone].
 */
internal object ToneEngine {

    /**
     * Apply [tone] to the last word in [buffer]. Returns true on success.
     * If [tone] equals the existing tone, the tone is cleared (UniKey-style
     * "press tone again to revert").
     */
    fun applyToLastWord(buffer: StringBuilder, tone: Tone): Boolean {
        val wordStart = lastWordStart(buffer)
        val word = buffer.substring(wordStart)
        if (word.isEmpty()) return false
        val pos = findMainVowel(word) ?: return false
        val absPos = wordStart + pos
        val existing = VowelTable.toneOf(buffer[absPos])
        val newTone = if (existing == tone && tone != Tone.NONE) Tone.NONE else tone
        buffer.setCharAt(absPos, VowelTable.replaceTone(buffer[absPos], newTone))
        return true
    }

    /**
     * Index in [word] of the vowel that should receive the tone, or null if
     * the word contains no vowels.
     */
    fun findMainVowel(word: String): Int? {
        if (word.isEmpty()) return null
        val (clusterStart, clusterEnd) = findVowelCluster(word) ?: return null
        // Priority modified vowel: pick the LAST one in the cluster. This
        // resolves diphthongs with two modified vowels (e.g. "ươ" -> ơ as in
        // "đường") in line with Vietnamese tone-placement convention.
        var lastPriority: Int? = null
        for (i in clusterStart until clusterEnd) {
            if (VowelTable.isPriorityBase(word[i])) lastPriority = i
        }
        if (lastPriority != null) return lastPriority
        val len = clusterEnd - clusterStart
        return when {
            len == 1 -> clusterStart
            len == 2 -> {
                val endsWithConsonant = clusterEnd < word.length
                if (endsWithConsonant) clusterStart + 1 else clusterStart
            }
            else -> clusterEnd - 2 // second-to-last
        }
    }

    /**
     * Returns the [start, endExclusive) range of the main vowel cluster within
     * [word], or null if no vowels are present. Skips "qu" and "gi" prefixes
     * by treating their u/i as a consonant.
     */
    private fun findVowelCluster(word: String): Pair<Int, Int>? {
        val skip = leadingConsonantSkip(word)
        var i = skip
        // Find first vowel.
        while (i < word.length && !VowelTable.isVowel(word[i])) i++
        if (i >= word.length) return null
        val start = i
        var j = start
        while (j < word.length && VowelTable.isVowel(word[j])) j++
        return start to j
    }

    /** Returns the offset to skip past "qu" or "gi" prefix; otherwise 0. */
    private fun leadingConsonantSkip(word: String): Int {
        if (word.length < 2) return 0
        val c0 = word[0].lowercaseChar()
        val c1 = word[1].lowercaseChar()
        if (c0 == 'q' && c1 == 'u') return 2
        // For "gi": skip only when followed by another vowel (so 'gi' alone keeps 'i' as the vowel).
        if (c0 == 'g' && c1 == 'i' && word.length > 2 && VowelTable.isVowel(word[2])) return 2
        return 0
    }

    /** Index in [buffer] where the last word starts (after the last whitespace/punctuation). */
    fun lastWordStart(buffer: StringBuilder): Int {
        var i = buffer.length - 1
        while (i >= 0 && isWordChar(buffer[i])) i--
        return i + 1
    }

    /** Word char = letter (incl. Vietnamese vowels) plus "đ". */
    fun isWordChar(c: Char): Boolean {
        if (c.isLetter()) return true
        return false
    }
}
