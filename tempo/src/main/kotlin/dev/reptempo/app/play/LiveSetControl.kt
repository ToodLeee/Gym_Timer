package dev.reptempo.app.play

import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What a headphone button can send. Stop counts as pause. */
enum class HeadphoneKey { TOGGLE, PLAY, PAUSE }

/** Asks other apps to turn their music down. */
interface Focus {
    fun request()
    fun release()
}

/** The foreground service that keeps a set alive with the screen off. */
interface ServiceSwitch {
    /** [onReady] once the service is in the foreground. */
    fun start(exercise: Exercise, settings: Settings, onReady: () -> Unit)
    fun stop()
}

/**
 * Runs the sets. Everything is called on the main thread; [onMain] brings the player's messages there.
 * A set keeps the exercise and the settings it started with, and never starts again by itself.
 */
class LiveSetControl(
    private val repo: Repo, private val player: Player, private val focus: Focus, private val service: ServiceSwitch,
    private val voiceFiles: VoiceFiles, private val onMain: (() -> Unit) -> Unit,
) : SetControl {
    private val flow = MutableStateFlow<SetState>(SetState.Idle)
    override val state: StateFlow<SetState> = flow.asStateFlow()

    val voices: List<VoiceInfo> by lazy { findVoices(voiceFiles) }
    private var clips: Pair<String, VoiceClips>? = null

    /** Counts up with everything that plays, so that late messages of something older are ignored. */
    private var turn = 0

    /** Earbuds send pause when they are taken out. The play they send when they are back in must neither start nor end a set. */
    private var ignorePlay = false
    /** The last key was such a play. Then a pause comes from a button that sends both in turns, not from an earbud. */
    private var ignoredPlay = false

    override fun start(exerciseId: String) {
        val exercise = repo.find(exerciseId) ?: return
        stop()
        quiet()
        val settings = repo.settings.value
        val (e, s) = withExistingVoice(exercise, settings)
        repo.setSettings(settings.copy(lastExerciseId = exerciseId))
        val mine = ++turn
        flow.value = SetState.Running(e, s)
        service.start(e, s) {
            if (turn == mine) {
                if (s.music == Music.TURNED_DOWN) focus.request()
                val voice = clipsFor(e, s)
                val sections = setSections(e, s, clipMs(voice)).iterator()
                player.play({ if (sections.hasNext()) mix(sections.next(), s, voice) else null }) { heardAll -> onMain { if (turn == mine) end(heardAll) } }
            }
        }
    }

    override fun stop() {
        if (flow.value is SetState.Running) end(heardAll = false)
    }

    private fun end(heardAll: Boolean) {
        val (e, s) = flow.value as? SetState.Running ?: return
        val reps = if (e.endless) 0 else if (heardAll) e.reps else repsDone(e, s, player.positionMs())
        // After the last rep only the melody is left: whoever stops then has finished the set.
        val reachedTarget = heardAll || progressAt(e, s, player.positionMs()).stage == Stage.ENDED
        turn++
        player.stop()
        focus.release()
        flow.value = SetState.Ended(e, s, reachedTarget, reps)
        service.stop()
    }

    override fun close() {
        if (flow.value is SetState.Ended) flow.value = SetState.Idle
    }

    override fun positionMs(): Int = player.positionMs()

    // What the service and the activity report

    fun focusLost() = silence()
    fun phoneRings() = silence()
    fun unplugged() { if ((flow.value as? SetState.Running)?.settings?.stopWhenUnplugged != false) silence() }

    /** Ends whatever plays: a set, or a sound to listen to. */
    private fun silence() { if (flow.value is SetState.Running) stop() else quiet() }

    /** Stops the set, or starts [openExerciseId]; pause never starts one. False if the button belongs to another app. */
    fun headphoneButton(openExerciseId: String?, key: HeadphoneKey = HeadphoneKey.TOGGLE): Boolean {
        if (!repo.settings.value.headphoneButton) return false
        val running = flow.value is SetState.Running
        val ignore = key == HeadphoneKey.PLAY && ignorePlay
        ignorePlay = key == HeadphoneKey.PAUSE && (running || !ignoredPlay)
        ignoredPlay = ignore
        when {
            ignore -> {}
            running || key == HeadphoneKey.PAUSE -> silence()
            else -> start(openExerciseId ?: return false)
        }
        return true
    }

    // Listening without a set

    override fun preview(e: Exercise, s: Settings) {
        val (exercise, settings) = withExistingVoice(e, s)
        val voice = clipsFor(exercise, settings)
        playOnce(previewSection(exercise, settings, clipMs(voice)), settings, voice)
    }

    override fun hear(sounds: List<Event>) {
        // The silence at the start is for wireless headphones that are still asleep.
        val events = sounds.map { it.copy(atMs = it.atMs + 200) }
        playOnce(Section(events.maxOf { it.atMs + it.sound.lengthMs { 0 } } + 100, events), repo.settings.value, null)
    }

    private fun playOnce(section: Section, s: Settings, voice: VoiceClips?) {
        if (flow.value is SetState.Running) return
        val mine = ++turn
        if (s.music == Music.TURNED_DOWN) focus.request()
        var left: Section? = section
        player.play({ left?.let { left = null; mix(it, s, voice) } }) { onMain { if (turn == mine) focus.release() } }
    }

    override fun quiet() {
        if (flow.value is SetState.Running) return
        turn++
        player.stop()
        focus.release()
    }

    /** A saved voice may be gone in a newer version of the app. Then, and before one was chosen, the first one counts, as the screens show it. */
    private fun withExistingVoice(e: Exercise, s: Settings): Pair<Exercise, Settings> {
        fun known(id: String?) = id.takeIf { voices.any { v -> v.id == it } }
        return e.copy(voice = known(e.voice)) to s.copy(voice = known(s.voice) ?: voices.firstOrNull()?.id)
    }

    private fun clipsFor(e: Exercise, s: Settings): VoiceClips? {
        val o = e.withOptions(s)
        val id = o.voice.takeIf { o.cues != Cues.BEEPS } ?: return null
        return (clips?.takeIf { it.first == id } ?: (id to VoiceClips(voiceFiles, id)).also { clips = it }).second
    }

    private fun clipMs(voice: VoiceClips?): (Say) -> Int = { say -> voice?.ms(say) ?: 0 }
}
