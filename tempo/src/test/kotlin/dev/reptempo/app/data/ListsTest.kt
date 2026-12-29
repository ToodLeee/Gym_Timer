package dev.reptempo.app.data

import dev.reptempo.app.domain.*
import java.io.File
import kotlin.test.*
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class ListsTest {
    @get:Rule val dir = TemporaryFolder()
    private fun repo() = Repo(dir.root)

    @Test fun everythingIsBackAfterARestart() {
        val id = repo().run {
            toggleFavorite("pull-up"); toggleFavorite("dip"); toggleFavorite("pull-up")
            val r = newRoutine("Monday"); saveRoutine(r.copy(exerciseIds = listOf("dip", "pull-up")))
            newRoutine("Friday"); show(Mode.ROUTINES); showRoutine(r.id); save(find(CUSTOM_ID)!!.copy(lower = 9))
            r.id
        }
        val l = repo().lists.value
        assertEquals(listOf("dip"), l.favorites); assertEquals(listOf("Monday", "Friday"), l.routines.map { it.name })
        assertEquals(listOf("dip", "pull-up"), l.routines[0].exerciseIds); assertEquals(Mode.ROUTINES, l.mode); assertEquals(id, l.shownRoutine?.id)
        assertEquals(9, l.custom.lower)
    }

    @Test fun aNewRoutineIsShown() { val r = repo(); val a = r.newRoutine("A"); assertEquals(a, r.lists.value.shownRoutine); val b = r.newRoutine("B"); assertEquals(b, r.lists.value.shownRoutine) }

    @Test fun deletingARoutineShowsAnotherOne() {
        val r = repo(); val (a, b) = r.newRoutine("A") to r.newRoutine("B")
        r.deleteRoutine(b.id); assertEquals(a, r.lists.value.shownRoutine); r.deleteRoutine(a.id); assertNull(r.lists.value.shownRoutine)
    }

    @Test fun aRoutineNeedsAName() { val r = repo(); val a = r.newRoutine("A"); r.saveRoutine(a.copy(name = " ")); assertEquals("A", r.lists.value.routines[0].name) }

    @Test fun customIsATimerButNoExercise() {
        val r = repo()
        assertEquals(emptyList(), problems(r.find(CUSTOM_ID)!!)); assertTrue(r.find(CUSTOM_ID)!!.endless)
        assertTrue(r.exercises.value.none { it.id == CUSTOM_ID })
        r.save(r.find(CUSTOM_ID)!!.copy(lower = 0)); assertEquals(CUSTOM.lower, r.find(CUSTOM_ID)!!.lower)
        r.setSettings(Settings(lastExerciseId = CUSTOM_ID)); assertEquals(CUSTOM_ID, r.lastUsed().id)
    }

    @Test fun customBecomesAFavorite() {
        val r = repo(); r.save(CUSTOM.copy(lower = 9, endless = false, reps = 12))
        val e = r.keepCustom(" Mine ")
        assertEquals("Mine", e.name); assertEquals(9, e.lower); assertEquals(12, e.reps); assertEquals(Group.OTHER, e.group)
        assertTrue(r.isOwn(e.id)); assertEquals(e, r.find(e.id)); assertEquals(listOf(e.id), r.lists.value.favorites)
        r.save(e.copy(lower = 4)); assertEquals(9, r.find(CUSTOM_ID)!!.lower)
    }

    @Test fun deletedExercisesLeaveEveryList() {
        val r = repo(); val e = r.keepCustom("Mine"); val a = r.newRoutine("A"); r.saveRoutine(a.copy(exerciseIds = listOf("dip", e.id)))
        r.delete(e.id)
        assertEquals(emptyList(), r.lists.value.favorites); assertEquals(listOf("dip"), r.lists.value.routines[0].exerciseIds)
    }

    /** Whatever a file says, the screens get lists they can show. */
    @Test fun strangeFiles() {
        val file = File(dir.root, "lists.json")
        file.writeText("""{"favorites":["dip","gone","dip"],"routines":[{"id":"a","name":"A","exerciseIds":["gone","pull-up","pull-up"]}],"mode":"NONSENSE","routineId":"gone","custom":{"id":"x"}}""")
        // A custom timer that can't be read costs the rest nothing.
        val l = repo().lists.value
        assertEquals(listOf("dip"), l.favorites); assertEquals(listOf("pull-up"), l.routines[0].exerciseIds)
        assertEquals(Mode.CUSTOM, l.mode); assertEquals("a", l.shownRoutine?.id); assertEquals(CUSTOM, l.custom)
        file.writeText("xx"); assertEquals(Lists(), repo().lists.value)
    }
}
