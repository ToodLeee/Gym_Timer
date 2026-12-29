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
import kotlinx.serialization.json.JsonObject

/** Exercises, settings and lists. Only changed and own exercises are saved, so better defaults reach all the others. */
class Repo(dir: File) {
    private val originals = catalog.associateBy { it.id }
    private val settingsStore = JsonStore(dir, "settings", Settings.serializer(), Settings())
    private val exerciseStore = JsonStore(dir, "exercises", ListSerializer(JsonElement.serializer()), emptyList())

    /** By id. */
    private var saved: Map<String, Exercise> = exerciseStore.read()
        // One by one, so that an unreadable entry doesn't affect the others.
        .mapNotNull { runCatching { json.decodeFromJsonElement(Exercise.serializer(), it) }.getOrNull() }
        .filter { problems(it).isEmpty() && it != originals[it.id] }.associateBy { it.id }

    private val listStore = JsonStore(dir, "lists", JsonObject.serializer(), JsonObject(emptyMap()))

    private val exerciseFlow = MutableStateFlow(list())
    private val settingsFlow = MutableStateFlow(settingsStore.read())

    /** The 40 in their order with your changes, then your own by name. */
    val exercises: StateFlow<List<Exercise>> = exerciseFlow.asStateFlow()
    val settings: StateFlow<Settings> = settingsFlow.asStateFlow()
    private val listFlow = MutableStateFlow(readLists())
    val lists: StateFlow<Lists> = listFlow.asStateFlow()

    private fun list() = catalog.map { saved[it.id] ?: it } + saved.values.filter { isOwn(it.id) }.sortedBy { it.name.lowercase() }

    /** Knows the custom timer too. */
    fun find(id: String?): Exercise? = if (id == CUSTOM_ID) lists.value.custom else exercises.value.find { it.id == id }

    /** The last used exercise, or the first one of the list before the first set. */
    fun lastUsed(): Exercise = find(settings.value.lastExerciseId) ?: exercises.value.first()

    /** Does nothing if it has [problems]. */
    fun save(e: Exercise) {
        if (problems(e).isNotEmpty()) return
        if (e.id == CUSTOM_ID) setLists(lists.value.copy(custom = e))
        else put(if (e == originals[e.id]) saved - e.id else saved + (e.id to e))
    }

    fun isOwn(id: String): Boolean = id !in originals
    fun isChanged(id: String): Boolean = !isOwn(id) && id in saved

    fun reset(id: String) { if (!isOwn(id)) put(saved - id) }
    fun delete(id: String) {
        if (!isOwn(id)) return
        put(saved - id)
        setLists(lists.value.run { copy(favorites - id, routines.map { it.copy(exerciseIds = it.exerciseIds - id) }) })
        if (settings.value.lastExerciseId == id) setSettings(settings.value.copy(lastExerciseId = null))
    }

    fun copy(id: String): Exercise {
        val e = find(id)!!
        return e.copy(id = newId(), name = e.name.take(NAME_MAX - 5) + " copy").also(::save)
    }

    /** The custom timer as an own exercise and a favorite. */
    fun keepCustom(name: String): Exercise = lists.value.custom.copy(id = newId(), name = name.trim()).also { save(it); toggleFavorite(it.id) }

    fun toggleFavorite(id: String) = setLists(lists.value.run { copy(favorites = if (id in favorites) favorites - id else favorites + id) })

    /** Empty, and shown from now on. */
    fun newRoutine(name: String): Routine = Routine("routine-" + UUID.randomUUID(), name).also { setLists(lists.value.run { copy(routines = routines + it, routineId = it.id) }) }
    fun saveRoutine(r: Routine) { if (r.name.isNotBlank()) setLists(lists.value.run { copy(routines = routines.map { if (it.id == r.id) r else it }) }) }
    fun deleteRoutine(id: String) = setLists(lists.value.run { copy(routines = routines.filter { it.id != id }) })
    fun show(mode: Mode) = setLists(lists.value.copy(mode = mode))
    fun showRoutine(id: String) = setLists(lists.value.copy(routineId = id))

    private fun setLists(l: Lists) {
        if (l == listFlow.value) return
        listFlow.value = l
        write { listStore.write(json.encodeToJsonElement(Lists.serializer(), l) as JsonObject) }
    }

    /** Part by part, so that one that can't be read doesn't affect the others. Without exercises that are gone. */
    private fun readLists(): Lists {
        val saved = listStore.read()
        fun part(name: String) = saved[name]?.let { runCatching { json.decodeFromJsonElement(Lists.serializer(), JsonObject(mapOf(name to it))) }.getOrNull() } ?: Lists()
        fun List<String>.known() = distinct().filter { find -> exerciseFlow.value.any { it.id == find } }
        return Lists(part("favorites").favorites.known(), part("routines").routines.map { it.copy(exerciseIds = it.exerciseIds.known()) },
            part("custom").custom.takeIf { it.id == CUSTOM_ID && problems(it).isEmpty() } ?: CUSTOM, part("mode").mode, part("routineId").routineId)
    }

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
