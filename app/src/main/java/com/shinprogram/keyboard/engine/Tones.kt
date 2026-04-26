package com.shinprogram.keyboard.engine

/**
 * Vietnamese tonal marks. The order here matches the numeric order used in
 * VNI (1..5) so callers can map ints to enum values directly.
 */
enum class Tone {
    NONE,    // no tone
    ACUTE,   // sắc   (1 / s)
    GRAVE,   // huyền (2 / f)
    HOOK,    // hỏi   (3 / r)
    TILDE,   // ngã   (4 / x)
    DOT;     // nặng  (5 / j)

    companion object {
        fun fromTelexKey(c: Char): Tone? = when (c.lowercaseChar()) {
            's' -> ACUTE
            'f' -> GRAVE
            'r' -> HOOK
            'x' -> TILDE
            'j' -> DOT
            'z' -> NONE // Telex convention: 'z' clears tone.
            else -> null
        }

        fun fromVniKey(c: Char): Tone? = when (c) {
            '1' -> ACUTE
            '2' -> GRAVE
            '3' -> HOOK
            '4' -> TILDE
            '5' -> DOT
            '0' -> NONE // VNI convention: '0' clears tone.
            else -> null
        }
    }
}
