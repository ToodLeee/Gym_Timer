package dev.reptempo.app.play

import dev.reptempo.app.domain.Event
import dev.reptempo.app.domain.Exercise
import dev.reptempo.app.domain.Settings
import kotlinx.coroutines.flow.StateFlow

/** What screens may ask for. */
interface SetControl {
    val state: StateFlow<SetState>
    /** Ends a running set first. */
    fun start(exerciseId: String)
    fun stop()
    /** Leaves the end screen. */
    fun close()
    fun positionMs(): Int
    /** One rep. A new call replaces the old one. */
    fun preview(e: Exercise, s: Settings)
    /** For the buttons in the Sounds tab. */
    fun hear(sounds: List<Event>)
    /** Ends a preview, not a set. */
    fun quiet()
}

sealed interface SetState {
    data object Idle : SetState
    data class Running(val exercise: Exercise, val settings: Settings) : SetState
    data class Ended(val exercise: Exercise, val settings: Settings, val reachedTarget: Boolean, val reps: Int) : SetState
}
