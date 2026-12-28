package dev.reptempo.app.play

import dev.reptempo.app.domain.Section
import dev.reptempo.app.domain.Settings
import dev.reptempo.app.domain.Sound
import kotlin.math.roundToInt

/** A section as samples. A sound at t ms starts at sample t × 48. */
fun mix(section: Section, s: Settings, voice: VoiceClips?): ShortArray {
    val out = ShortArray(section.lengthMs * PER_MS)
    val tones = HashMap<Sound, FloatArray>()
    for ((atMs, sound) in section.events) {
        val start = atMs * PER_MS
        if (sound is Sound.Spoken) {
            val clip = voice!![sound.say]
            for (i in 0 until minOf(clip.size, out.size - start)) out[start + i] = (clip[i] * s.voiceVolume / 100).toShort()
        } else {
            val volume = (if (sound is Sound.Beat) s.beatVolume else s.signalVolume) / 100f * Short.MAX_VALUE
            val tone = tones.getOrPut(sound) { tone(sound) }
            // The timing leaves no two sounds at the same moment, so nothing has to be added up.
            for (i in 0 until minOf(tone.size, out.size - start)) out[start + i] = (tone[i] * volume).roundToInt().toShort()
        }
    }
    return out
}
