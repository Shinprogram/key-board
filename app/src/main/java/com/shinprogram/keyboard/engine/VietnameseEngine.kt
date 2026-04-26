package com.shinprogram.keyboard.engine

/**
 * Stateless transformation engine.
 *
 * The IME tracks the user's literal keystrokes ("raw") in a per-syllable
 * buffer, and asks this engine to render them. Re-rendering on every key
 * press keeps the implementation small and mistake-proof.
 *
 * Performance: O(N) in the length of the current word per key press; words
 * are short, so this is negligible.
 */
object VietnameseEngine {

    /**
     * Transform a raw keystroke sequence under [mode] into its displayed form.
     *
     * The input is processed left-to-right:
     *   1. Append the next char to the working buffer.
     *   2. Try a base digraph transform (aa, aw, oo, ...).
     *   3. If the char is a tone key, attempt to place the tone on the
     *      current syllable's main vowel. If successful, the tone key char
     *      is removed; if it cannot be placed, it is left in place as a
     *      regular character.
     */
    fun transform(raw: String, mode: InputMode): String {
        if (mode == InputMode.OFF) return raw
        val buf = StringBuilder(raw.length)
        for (c in raw) {
            buf.append(c)
            // 1) Try base transform first (aa -> â etc).
            val didBase = BaseTransform.applyAtTail(buf, mode)
            if (didBase) continue
            // 2) If c is a tone key and applying it to the current syllable produces a
            //    valid tone, drop the tone key char from the buffer.
            val tone = BaseTransform.decodeToneKey(c, mode)
            if (tone != null) {
                // Pop the tone key char and try to apply.
                buf.setLength(buf.length - 1)
                if (!ToneEngine.applyToLastWord(buf, tone)) {
                    // Couldn't place (no vowel yet) -- restore the literal key.
                    buf.append(c)
                }
            }
        }
        return buf.toString()
    }

    /** Public alias used by the spec: `transformWord`. */
    fun transformWord(word: String, mode: InputMode): String = transform(word, mode)

    /** Public alias used by the spec: `applyBaseTransform`. */
    fun applyBaseTransform(word: String, mode: InputMode): String {
        val buf = StringBuilder(word)
        BaseTransform.applyAtTail(buf, mode)
        return buf.toString()
    }

    /** Public alias used by the spec: `applyTone`. */
    fun applyTone(word: String, tone: Tone): String {
        val buf = StringBuilder(word)
        ToneEngine.applyToLastWord(buf, tone)
        return buf.toString()
    }

    /** Public alias used by the spec: `findMainVowel`. */
    fun findMainVowel(word: String): Int? = ToneEngine.findMainVowel(word)
}
