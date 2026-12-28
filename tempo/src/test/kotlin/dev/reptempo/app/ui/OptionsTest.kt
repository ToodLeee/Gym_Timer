package dev.reptempo.app.ui

import dev.reptempo.app.domain.*
import dev.reptempo.app.ui.options.*
import kotlin.test.*
import kotlinx.serialization.json.*

class OptionsTest {
    private val voices = listOf(VoiceInfo("a", "Normal"), VoiceInfo("b", "Aggressive"))
    private val all = soundOptions(voices) + settingOptions

    @Test fun everyChoiceReadsBack() = all.forEach { o -> o.choices.indices.forEach { i -> assertEquals(i, o.read(o.write(Settings(), i)), "${o.label} ${o.choices[i]}") } }

    @Test fun everySettingHasAnOption() {
        val json = Json { encodeDefaults = true }
        fun fields(s: Settings) = json.encodeToJsonElement(s).jsonObject
        val base = fields(Settings())
        val changed = all.flatMap { o -> o.choices.indices.flatMap { i -> fields(o.write(Settings(), i)).filter { (k, v) -> base[k] != v }.keys } }.toSet()
        assertEquals(base.keys - "lastExerciseId", changed)
    }

    @Test fun voiceOptionsNeedAVoice() {
        assertTrue(soundOptions(emptyList()).none { it.needsVoice }); assertEquals(4, soundOptions(voices.take(1)).count { it.needsVoice })
    }

    @Test fun defaults() = assertEquals(
        listOf("Follows the weight", "Medium", "Every 0.5 s", "on", "50 %", "100 %", "10 s", "8 reps", "60 min", "Turned down", "on", "on", "on", "Night"),
        (soundOptions(emptyList()) + settingOptions).map { it.choices[it.read(Settings())] })
}
