package com.shinprogram.keyboard.engine

/** Vietnamese input modes supported by the engine. */
enum class InputMode {
    TELEX,
    VNI,
    /** No transformation; raw keystrokes pass through. */
    OFF;

    companion object {
        fun fromName(name: String?): InputMode = when (name?.uppercase()) {
            "VNI" -> VNI
            "OFF", "NONE", "ENGLISH" -> OFF
            else -> TELEX
        }
    }
}
