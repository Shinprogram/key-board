package com.shinprogram.keyboard.ime

/**
 * Logical key codes used internally by the [KeyboardView]. Letter keys are
 * encoded by the unicode value of the character itself; special keys use
 * negative integers to avoid collisions.
 */
object Keys {
    const val SHIFT = -1
    const val DELETE = -2
    const val ENTER = -3
    const val SPACE = -4
    const val MODE_NUM = -5      // 123
    const val MODE_LETTER = -6   // ABC
    const val EMOJI_PANEL = -7
    const val STICKER_PANEL = -8
    const val CLIPBOARD_PANEL = -9
    const val LANG_TOGGLE = -10
    const val DOT = '.'.code
    const val COMMA = ','.code
}

/**
 * Definition of one logical key in a row.
 *
 * @param code negative special-code or unicode codepoint
 * @param label primary label shown on the key
 * @param weight relative width weight within the row (defaults to 1)
 * @param longPress optional secondary char inserted on long press
 */
data class KeyDef(
    val code: Int,
    val label: String,
    val weight: Float = 1f,
    val longPress: String? = null,
)

/** A row of [KeyDef]s; rendered horizontally. */
data class KeyRow(val keys: List<KeyDef>)

/** A complete keyboard layout (a stack of rows). */
data class KeyboardLayout(val rows: List<KeyRow>)

object KeyboardLayouts {

    private fun letter(c: Char, longPress: String? = null) =
        KeyDef(c.code, c.toString(), longPress = longPress)

    /** Optional digit row enabled in settings. */
    val NUMBER_ROW: KeyRow = KeyRow(
        listOf("1","2","3","4","5","6","7","8","9","0").map { KeyDef(it[0].code, it) }
    )

    /** Standard QWERTY layout (lowercase). Long-press produces accented variants. */
    val LETTER_LOWER: KeyboardLayout = KeyboardLayout(rows = listOf(
        KeyRow(listOf(
            letter('q'), letter('w'), letter('e', "êéèẻẽẹ"), letter('r'),
            letter('t'), letter('y', "ýỳỷỹỵ"), letter('u', "ưúùủũụ"),
            letter('i', "íìỉĩị"), letter('o', "ôơóòỏõọ"), letter('p'),
        )),
        KeyRow(listOf(
            letter('a', "ăâáàảãạ"), letter('s'), letter('d', "đ"), letter('f'),
            letter('g'), letter('h'), letter('j'), letter('k'), letter('l'),
        )),
        KeyRow(listOf(
            KeyDef(Keys.SHIFT, "⇧", weight = 1.5f),
            letter('z'), letter('x'), letter('c'), letter('v'),
            letter('b'), letter('n'), letter('m'),
            KeyDef(Keys.DELETE, "⌫", weight = 1.5f),
        )),
        KeyRow(listOf(
            KeyDef(Keys.MODE_NUM, "123", weight = 1.5f),
            KeyDef(Keys.EMOJI_PANEL, "☻"),
            KeyDef(Keys.LANG_TOGGLE, "VI"),
            KeyDef(Keys.SPACE, "space", weight = 4f),
            KeyDef(Keys.COMMA, ","),
            KeyDef(Keys.DOT, "."),
            KeyDef(Keys.ENTER, "⏎", weight = 1.5f),
        )),
    ))

    val LETTER_UPPER: KeyboardLayout = KeyboardLayout(rows = LETTER_LOWER.rows.map { row ->
        KeyRow(row.keys.map { k ->
            if (k.code in 'a'.code..'z'.code) {
                k.copy(code = (k.label[0].uppercaseChar()).code, label = k.label.uppercase())
            } else if (k.code == Keys.SHIFT) {
                k.copy(label = "⇪")
            } else k
        })
    })

    val SYMBOLS: KeyboardLayout = KeyboardLayout(rows = listOf(
        KeyRow("1234567890".map { KeyDef(it.code, it.toString()) }),
        KeyRow("@#\$_&-+()/".map { KeyDef(it.code, it.toString()) }),
        KeyRow(listOf(
            KeyDef(Keys.SHIFT, "=\\<", weight = 1.5f),
        ) + "*\"':;!?".map { KeyDef(it.code, it.toString()) } + listOf(
            KeyDef(Keys.DELETE, "⌫", weight = 1.5f),
        )),
        KeyRow(listOf(
            KeyDef(Keys.MODE_LETTER, "ABC", weight = 1.5f),
            KeyDef(Keys.EMOJI_PANEL, "☻"),
            KeyDef(Keys.SPACE, "space", weight = 4f),
            KeyDef(Keys.COMMA, ","),
            KeyDef(Keys.DOT, "."),
            KeyDef(Keys.ENTER, "⏎", weight = 1.5f),
        )),
    ))
}
