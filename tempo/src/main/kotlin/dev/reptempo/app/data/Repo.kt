package dev.reptempo.app.data

import dev.reptempo.app.domain.*
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement

/** Exercises and settings. Only changed and own exercises are saved, so better defaults reach all the others. */
class Repo(dir: File) {
    private val originals = catalog.associateBy { it.id }
    private val settingsStore = JsonStore(dir, "settings", Settings.serializer(), Settings())
    private val exerciseStore = JsonStore(dir, "exercises", ListSerializer(JsonElement.serializer()), emptyList())

    /** By id. */
    private var saved: Map<String, Exercise> = exerciseStore.read()
        // One by one, so that an unreadable entry doesn't affect the others.
        .mapNotNull { runCatching { json.decodeFromJsonElement(Exercise.serializer(), it) }.getOrNull() }
        .filter { problems(it).isEmpty() && it != originals[it.id] }.associateBy { it.id }

    private val exerciseFlow = MutableStateFlow(list())
    private val settingsFlow = MutableStateFlow(settingsStore.read())

    /** The 40 in their order with your changes, then your own by name. */
    val exercises: StateFlow<List<Exercise>> = exerciseFlow.asStateFlow()
    val settings: StateFlow<Settings> = settingsFlow.asStateFlow()

    private fun list() = catalog.map { saved[it.id] ?: it } + saved.values.filter { isOwn(it.id) }.sortedBy { it.name.lowercase() }

    fun find(id: String?): Exercise? = exercises.value.find { it.id == id }

    /** The last used exercise, or the first one of the list before the first set. */
    fun lastUsed(): Exercise = find(settings.value.lastExerciseId) ?: exercises.value.first()

    /** Does nothing if it has [problems]. */
    fun save(e: Exercise) {
        if (problems(e).isEmpty()) put(if (e == originals[e.id]) saved - e.id else saved + (e.id to e))
    }

    fun isOwn(id: String): Boolean = id !in originals
    fun isChanged(id: String): Boolean = !isOwn(id) && id in saved

    fun reset(id: String) { if (!isOwn(id)) put(saved - id) }
    fun delete(id: String) {
        if (!isOwn(id)) return
        put(saved - id)
        if (settings.value.lastExerciseId == id) setSettings(settings.value.copy(lastExerciseId = null))
    }

    fun copy(id: String): Exercise {
        val e = find(id)!!
        return e.copy(id = newId(), name = e.name.take(NAME_MAX - 5) + " copy").also(::save)
    }

    fun create(): Exercise =
        Exercise(newId(), "New exercise", Group.CHEST, FirstMove.LOWER, 5, 1, 3, 1, Word.DOWN, Word.HOLD, Word.PRESS,
            settings.value.newEndless, settings.value.newReps).also(::save)

    fun setSettings(s: Settings) {
        settingsFlow.value = s
        write { settingsStore.write(s) }
    }

    /** Your exercises stay, and which one you used last. */
    fun resetSettings() = setSettings(Settings(lastExerciseId = settings.value.lastExerciseId))

    private fun newId() = "own-" + UUID.randomUUID()

    private fun put(new: Map<String, Exercise>) {
        saved = new
        exerciseFlow.value = list()
        write { exerciseStore.write(new.values.map { json.encodeToJsonElement(Exercise.serializer(), it) }) }
    }

    /** With a full storage the change counts until the app is closed. */
    private fun write(action: () -> Unit) {
        try { action() } catch (_: IOException) {}
    }
}
