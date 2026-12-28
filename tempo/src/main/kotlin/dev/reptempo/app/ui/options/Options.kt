package dev.reptempo.app.ui.options

import dev.reptempo.app.domain.*
import dev.reptempo.app.ui.reps
import dev.shared.design.Design

enum class Kind { PICK, SWITCH, PERCENT, CHOICE }
enum class OptionGroup { BEEPS, VOLUME, VOICE, SET, DURING, DESIGN }

/** One row in Sounds or Settings. A new option needs one more line below, nothing else. */
data class Option(
    val label: String, val group: OptionGroup, val kind: Kind, val choices: List<String>,
    val read: (Settings) -> Int, val write: (Settings, Int) -> Settings, val needsVoice: Boolean = false,
)

private val onOff = listOf("on", "off")
private val percents = (10..100 step 10).toList()

private fun switch(label: String, group: OptionGroup, read: (Settings) -> Boolean, needsVoice: Boolean = false, write: (Settings, Boolean) -> Settings) =
    Option(label, group, Kind.SWITCH, onOff, { if (read(it)) 0 else 1 }, { s, i -> write(s, i == 0) }, needsVoice)

private fun percent(label: String, read: (Settings) -> Int, needsVoice: Boolean = false, write: (Settings, Int) -> Settings) =
    Option(label, OptionGroup.VOLUME, Kind.PERCENT, percents.map { "$it %" }, { percents.indexOf(read(it)).coerceAtLeast(0) }, { s, i -> write(s, percents[i]) }, needsVoice)

val pitchNames = listOf("Follows the weight", "Rising", "Falling", "Steady")
val beatNames = listOf("Every 0.5 s", "Every 1 s", "Off")
val cueNames = listOf("Beeps", "Voice", "Both")
private val countdowns = listOf(5, 10, 15, 20, 30)
private val limits = listOf(15, 30, 60, null)

fun soundOptions(voices: List<VoiceInfo>): List<Option> = listOf(
    Option("Pitch of the beat", OptionGroup.BEEPS, Kind.PICK, pitchNames, { it.pitch.ordinal }, { s, i -> s.copy(pitch = Pitch.entries[i]) }),
    Option("Tone height", OptionGroup.BEEPS, Kind.PICK, listOf("Low", "Medium", "High"), { it.toneHeight.ordinal }, { s, i -> s.copy(toneHeight = ToneHeight.entries[i]) }),
    Option("Beat", OptionGroup.BEEPS, Kind.PICK, beatNames, { it.beat.ordinal }, { s, i -> s.copy(beat = Beat.entries[i]) }),
    switch("Bells for the last two", OptionGroup.BEEPS, { it.lastRepBells }) { s, on -> s.copy(lastRepBells = on) },
    Option("Cues", OptionGroup.VOICE, Kind.CHOICE, cueNames, { it.cues.ordinal }, { s, i -> s.copy(cues = Cues.entries[i], voice = s.voice ?: voices.first().id) }, needsVoice = true),
    Option("Voice", OptionGroup.VOICE, Kind.PICK, voices.map { it.name }, { s -> voices.indexOfFirst { it.id == s.voice }.coerceAtLeast(0) }, { s, i -> s.copy(voice = voices[i].id) }, needsVoice = true),
    switch("Say the rep number", OptionGroup.VOICE, { it.sayNumbers }, needsVoice = true) { s, on -> s.copy(sayNumbers = on) },
    percent("Beat", { it.beatVolume }) { s, v -> s.copy(beatVolume = v) },
    percent("Signals", { it.signalVolume }) { s, v -> s.copy(signalVolume = v) },
    percent("Voice", { it.voiceVolume }, needsVoice = true) { s, v -> s.copy(voiceVolume = v) },
).filter { !it.needsVoice || voices.isNotEmpty() }

val settingOptions: List<Option> = listOf(
    Option("Countdown", OptionGroup.SET, Kind.PICK, countdowns.map { "$it s" }, { countdowns.indexOf(it.countdownSec).coerceAtLeast(0) }, { s, i -> s.copy(countdownSec = countdowns[i]) }),
    Option("New exercise starts with", OptionGroup.SET, Kind.PICK, listOf("Endless") + REPS.map(::reps), { if (it.newEndless) 0 else it.newReps },
        { s, i -> if (i == 0) s.copy(newEndless = true) else s.copy(newEndless = false, newReps = i) }),
    Option("Endless stops after", OptionGroup.SET, Kind.PICK, limits.map { if (it == null) "Never" else "$it min" }, { limits.indexOf(it.endlessLimitMin).coerceAtLeast(0) }, { s, i -> s.copy(endlessLimitMin = limits[i]) }),
    Option("Music", OptionGroup.DURING, Kind.PICK, listOf("Turned down", "Unchanged"), { it.music.ordinal }, { s, i -> s.copy(music = Music.entries[i]) }),
    switch("Screen stays on", OptionGroup.DURING, { it.screenOn }) { s, on -> s.copy(screenOn = on) },
    switch("Headphone button", OptionGroup.DURING, { it.headphoneButton }) { s, on -> s.copy(headphoneButton = on) },
    switch("Stop when unplugged", OptionGroup.DURING, { it.stopWhenUnplugged }) { s, on -> s.copy(stopWhenUnplugged = on) },
    Option("Design", OptionGroup.DESIGN, Kind.CHOICE, listOf("Signal", "Night", "Deco"), { it.design.ordinal }, { s, i -> s.copy(design = Design.entries[i]) }),
)
