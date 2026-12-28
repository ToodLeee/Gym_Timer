package dev.reptempo.app.data

import dev.reptempo.app.domain.*
import java.io.File
import kotlin.test.*
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class RepoTest {
    @get:Rule val dir = TemporaryFolder()
    private fun repo() = Repo(dir.root)
    private fun file(name: String) = File(dir.root, name)
    private val bench = catalog.first()

    @Test fun everythingIsBackAfterARestart() {
        val own = repo().run {
            save(bench.copy(lower = 8, reps = 5)); setSettings(Settings(newReps = 12, lastExerciseId = "dip"))
            create().also { save(it.copy(name = "Mine")) }
        }
        val r = repo()
        assertEquals(8, r.find("bench-press")!!.lower); assertEquals("Mine", r.find(own.id)!!.name); assertEquals(41, r.exercises.value.size)
        assertEquals(12, r.settings.value.newReps); assertEquals("dip", r.lastUsed().id)
    }

    @Test fun damagedFiles() {
        repo().run { save(bench.copy(lower = 8)); save(bench.copy(lower = 9)); setSettings(Settings(newReps = 3)) }
        file("exercises.json").writeText("xx")
        assertEquals(8, repo().find("bench-press")!!.lower)
        listOf("exercises.json", "exercises.bak", "settings.json", "settings.bak").forEach { file(it).writeText("xx") }
        assertEquals(catalog, repo().exercises.value); assertEquals(Settings(), repo().settings.value)
    }

    @Test fun oneUnreadableExerciseDoesNotAffectTheOthers() {
        repo().run { save(bench.copy(lowerWord = Word.SLOW)); save(catalog[1].copy(lower = 9)) }
        file("exercises.json").run { writeText(readText().replace("SLOW", "NONSENSE")) }
        assertEquals(bench, repo().find(bench.id)); assertEquals(9, repo().find(catalog[1].id)!!.lower)
    }

    @Test fun resetAndDelete() {
        val r = repo()
        r.save(bench.copy(lower = 8)); assertTrue(r.isChanged(bench.id))
        r.delete(bench.id); assertEquals(8, r.find(bench.id)!!.lower)
        r.reset(bench.id); assertEquals(bench, r.find(bench.id)); assertFalse(r.isChanged(bench.id))
        r.save(bench.copy(lower = 8)); r.save(bench); assertFalse(r.isChanged(bench.id))
        val own = r.create(); r.reset(own.id); assertNotNull(r.find(own.id)); r.delete(own.id); assertNull(r.find(own.id))
    }

    @Test fun copies() {
        val r = repo()
        val (a, b) = r.copy(bench.id) to r.copy(bench.id)
        assertNotEquals(a.id, b.id); assertEquals("Bench press copy", a.name); assertEquals(bench, r.find(bench.id)); assertTrue(r.isOwn(a.id))
        assertTrue(r.copy(r.create().also { r.save(it.copy(name = "x".repeat(40))) }.id).name.length <= 40)
    }

    /** "New exercise starts with" is about new ones only. */
    @Test fun newExercisesKeepWhatTheyStartedWith() {
        val r = repo(); r.setSettings(Settings(newReps = 12)); val a = r.create()
        r.setSettings(Settings(newEndless = true)); val b = r.create()
        r.setSettings(Settings(newReps = 5))
        fun shown(id: String) = r.find(id)!!.let { it.endless to it.reps }
        assertEquals(false to 12, shown(a.id)); assertTrue(shown(b.id).first); assertEquals(false to 8, shown(bench.id))
    }
    @Test fun changedAndBackIsNotChanged() {
        val r = repo(); r.save(bench.copy(reps = 9)); assertTrue(r.isChanged(bench.id))
        r.save(r.find(bench.id)!!.copy(reps = 8, endless = false)); assertFalse(r.isChanged(bench.id))
    }
    /** Earlier versions saved null for "as in Settings". */
    @Test fun readsFilesOfEarlierVersions() {
        repo().save(bench.copy(lower = 8, reps = 9))
        file("exercises.json").run { writeText(readText().replace("\"reps\":9", "\"reps\":null").replace("\"endless\":false", "\"endless\":null")) }
        assertEquals(8, repo().find(bench.id)!!.lower); assertEquals(8, repo().find(bench.id)!!.reps)
    }
    @Test fun deletingTheLastUsedOne() {
        val r = repo(); val own = r.create(); r.setSettings(Settings(lastExerciseId = own.id)); r.delete(own.id)
        assertNull(r.settings.value.lastExerciseId)
    }

    @Test fun problemsAreNotSaved() { val r = repo(); r.save(bench.copy(lower = 0)); assertEquals(bench, r.find(bench.id)) }

    @Test fun resetSettingsKeepsTheRest() {
        val r = repo(); r.save(bench.copy(lower = 8)); r.setSettings(Settings(newReps = 3, lastExerciseId = "dip")); r.resetSettings()
        assertEquals(Settings(lastExerciseId = "dip"), r.settings.value); assertEquals(8, r.find(bench.id)!!.lower)
    }
}
