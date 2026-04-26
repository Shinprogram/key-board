package com.shinprogram.keyboard.engine

/**
 * Lookup tables for Vietnamese vowels with their six tonal forms.
 *
 *  Columns (index): 0 = NONE, 1 = ACUTE, 2 = GRAVE, 3 = HOOK, 4 = TILDE, 5 = DOT
 *  Rows: a, ă, â, e, ê, i, o, ô, ơ, u, ư, y (lowercase + uppercase)
 *
 *  All lookup is O(1) using two HashMaps so the IME stays responsive while
 *  typing fast.
 */
internal object VowelTable {

    private val TABLE_LOWER: Array<CharArray> = arrayOf(
        charArrayOf('a', 'á', 'à', 'ả', 'ã', 'ạ'),
        charArrayOf('ă', 'ắ', 'ằ', 'ẳ', 'ẵ', 'ặ'),
        charArrayOf('â', 'ấ', 'ầ', 'ẩ', 'ẫ', 'ậ'),
        charArrayOf('e', 'é', 'è', 'ẻ', 'ẽ', 'ẹ'),
        charArrayOf('ê', 'ế', 'ề', 'ể', 'ễ', 'ệ'),
        charArrayOf('i', 'í', 'ì', 'ỉ', 'ĩ', 'ị'),
        charArrayOf('o', 'ó', 'ò', 'ỏ', 'õ', 'ọ'),
        charArrayOf('ô', 'ố', 'ồ', 'ổ', 'ỗ', 'ộ'),
        charArrayOf('ơ', 'ớ', 'ờ', 'ở', 'ỡ', 'ợ'),
        charArrayOf('u', 'ú', 'ù', 'ủ', 'ũ', 'ụ'),
        charArrayOf('ư', 'ứ', 'ừ', 'ử', 'ữ', 'ự'),
        charArrayOf('y', 'ý', 'ỳ', 'ỷ', 'ỹ', 'ỵ'),
    )

    private val TABLE_UPPER: Array<CharArray> = TABLE_LOWER.map { row ->
        CharArray(row.size) { row[it].uppercaseChar() }
    }.toTypedArray()

    /** All vowel characters (any tone, any case). */
    val ALL_VOWELS: Set<Char> = buildSet {
        TABLE_LOWER.forEach { row -> row.forEach { add(it) } }
        TABLE_UPPER.forEach { row -> row.forEach { add(it) } }
    }

    /** Pure base vowels (no tone, no diacritic) -- a/e/i/o/u/y. */
    val PLAIN_BASE_VOWELS: Set<Char> = setOf(
        'a', 'e', 'i', 'o', 'u', 'y',
        'A', 'E', 'I', 'O', 'U', 'Y',
    )

    /**
     * For each vowel char, the (rowIndex, toneIndex, isUpper) triple.
     * rowIndex is 0..11 in the lowercase TABLE.
     */
    private data class VowelInfo(val rowIndex: Int, val tone: Tone, val upper: Boolean)

    private val INFO: Map<Char, VowelInfo> = buildMap {
        for (r in TABLE_LOWER.indices) {
            for (t in TABLE_LOWER[r].indices) {
                put(TABLE_LOWER[r][t], VowelInfo(r, Tone.entries[t], upper = false))
                put(TABLE_UPPER[r][t], VowelInfo(r, Tone.entries[t], upper = true))
            }
        }
    }

    /** Returns true if [c] is any Vietnamese or ASCII vowel. */
    fun isVowel(c: Char): Boolean = INFO.containsKey(c)

    /** Returns the existing tone on [c], or NONE if [c] is plain or not a vowel. */
    fun toneOf(c: Char): Tone = INFO[c]?.tone ?: Tone.NONE

    /** Returns the bare-base char (a / ă / â / e / ê / ...) for any vowel, preserving case. */
    fun baseOf(c: Char): Char {
        val info = INFO[c] ?: return c
        return if (info.upper) TABLE_UPPER[info.rowIndex][0] else TABLE_LOWER[info.rowIndex][0]
    }

    /** Returns true if [c] is one of: ă â ê ô ơ ư (any case). */
    fun isPriorityBase(c: Char): Boolean {
        val info = INFO[c] ?: return false
        // Rows 1, 2, 4, 7, 8, 10 are ă, â, ê, ô, ơ, ư.
        return info.rowIndex in setOf(1, 2, 4, 7, 8, 10)
    }

    /** Compose [base] + [tone]. If [base] is not a vowel, returns [base] unchanged. */
    fun compose(base: Char, tone: Tone): Char {
        val info = INFO[base] ?: return base
        val table = if (info.upper) TABLE_UPPER else TABLE_LOWER
        return table[info.rowIndex][tone.ordinal]
    }

    /** Replace a vowel's tone with a new tone, keeping the base. */
    fun replaceTone(c: Char, tone: Tone): Char {
        val info = INFO[c] ?: return c
        val table = if (info.upper) TABLE_UPPER else TABLE_LOWER
        return table[info.rowIndex][tone.ordinal]
    }
}
