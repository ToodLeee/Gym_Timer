package dev.reptempo.app.domain

/** The cue words: shown on the screen now, spoken once there is a voice. */
enum class Word {
    DOWN, REST, PRESS, HOLD, BACK, PUSH, SQUEEZE, OPEN, RAISE, LOWER, PULL,
    UP, DRIVE, STAND, CURL, EXTEND, CRUNCH, IN, SLOW, STRETCH, KICK, STEP;

    /** "down" */
    val small: String get() = name.lowercase()

    /** "Down" */
    val big: String get() = small.replaceFirstChar(Char::uppercase)
}
