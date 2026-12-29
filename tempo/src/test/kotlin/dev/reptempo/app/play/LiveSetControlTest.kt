package dev.reptempo.app.play

import dev.reptempo.app.counted
import dev.reptempo.app.data.Repo
import dev.reptempo.app.domain.*
import kotlin.test.*
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class LiveSetControlTest {
    @get:Rule val dir = TemporaryFolder()
    private val repo by lazy { Repo(dir.root).apply { save(counted.first()) } }

    private val player = object : Player {
        var next: (() -> ShortArray?)? = null; var onEnd: (Boolean) -> Unit = {}; var ms = 0; var plays = 0
        override fun play(next: () -> ShortArray?, onEnd: (Boolean) -> Unit) { this.next = next; this.onEnd = onEnd; plays++ }
        override fun stop() { next = null }
        override fun positionMs() = ms
    }
    private val focus = object : Focus { var held = false; override fun request() { held = true }; override fun release() { held = false } }
    private val service = object : ServiceSwitch {
        var ready: (() -> Unit)? = null; var on = false
        override fun start(exercise: Exercise, settings: Settings, onReady: () -> Unit) { ready = onReady; on = true }
        override fun stop() { on = false }
    }
    private val noVoice = object : VoiceFiles { override fun folders() = emptyList<String>(); override fun open(path: String) = error(path) }
    private fun control(files: VoiceFiles = noVoice) = LiveSetControl(repo, player, focus, service, files) { it() }
    private fun started(id: String = "bench-press", files: VoiceFiles = noVoice) = control(files).apply { start(id); service.ready!!() }
    private fun assertEnded(c: LiveSetControl, reached: Boolean) {
        assertEquals(reached, (c.state.value as SetState.Ended).reachedTarget); assertNull(player.next); assertFalse(focus.held); assertFalse(service.on)
    }

    @Test fun playsOnlyOnceTheServiceIsInTheForeground() {
        val c = control(); c.start("dip")
        assertIs<SetState.Running>(c.state.value); assertNull(player.next); assertTrue(service.on)
        service.ready!!()
        assertNotNull(player.next); assertTrue(focus.held); assertEquals("dip", repo.settings.value.lastExerciseId)
    }
    @Test fun stoppedBeforeTheServiceIsUp() { val c = control(); c.start("dip"); c.stop(); service.ready!!(); assertNull(player.next); assertEnded(c, false) }
    @Test fun musicUnchanged() { repo.setSettings(Settings(music = Music.UNCHANGED)); started(); assertFalse(focus.held); assertNotNull(player.next) }
    @Test fun customRunsLikeAnyOther() { val c = started(CUSTOM_ID); assertNotNull(player.next); assertEquals(CUSTOM_ID, repo.lastUsed().id); c.stop(); c.start(CUSTOM_ID); assertIs<SetState.Running>(c.state.value) }
    @Test fun focusLost() { val c = started(); c.focusLost(); assertEnded(c, false) }
    @Test fun phoneRings() { val c = started(); c.phoneRings(); assertEnded(c, false) }
    @Test fun unplugged() { val c = started(); c.unplugged(); assertEnded(c, false) }
    @Test fun unpluggedButKeepsGoing() { repo.setSettings(Settings(stopWhenUnplugged = false)); val c = started(); c.unplugged(); assertIs<SetState.Running>(c.state.value) }
    @Test fun targetReached() { val c = started(); player.onEnd(true); assertEnded(c, true); assertEquals(8, (c.state.value as SetState.Ended).reps) }
    @Test fun stopCountsTheReps() { val c = started(); player.ms = 10_500 + 2 * 6000 + 100; c.stop(); assertEnded(c, false); assertEquals(2, (c.state.value as SetState.Ended).reps) }

    /** The last rep is done, only the melody is still playing. */
    @Test fun stopDuringTheMelodyIsAFinishedSet() {
        val c = started(); player.ms = 10_500 + 8 * 6000 - 900; c.stop()
        assertEnded(c, true); assertEquals(8, (c.state.value as SetState.Ended).reps)
    }

    @Test fun stopDuringTheMelodyOfAnEndlessSet() {
        repo.save(repo.find("dip")!!.copy(endless = true)); repo.setSettings(Settings(endlessLimitMin = 15))
        val c = started("dip"); player.ms = 10_500 + 15 * 60_000 - 100; c.stop(); assertEnded(c, false)
        c.start("dip"); service.ready!!(); player.ms = 10_500 + 15 * 60_000 + 700; c.stop(); assertEnded(c, true)
    }

    @Test fun startDuringASet() {
        val c = started(); val old = player.onEnd
        c.start("dip"); service.ready!!()
        assertEquals("dip", (c.state.value as SetState.Running).exercise.id); assertEquals(2, player.plays)
        old(true); assertIs<SetState.Running>(c.state.value)   // the late end of the first set changes nothing
    }

    @Test fun changesCountFromTheNextSet() {
        started()
        repo.save(repo.find("bench-press")!!.copy(lower = 8)); repo.setSettings(repo.settings.value.copy(countdownSec = 30))
        val lengths = generateSequence { player.next!!() }.map { it.size / 48 }.toList()
        assertEquals(listOf(500, 10_000) + List(7) { 6000 } + 6500, lengths)
    }

    @Test fun previewsAreIgnoredDuringASet() {
        val c = started(); c.preview(catalog[1], Settings()); c.hear(soundsOf(Meaning.LIFT, Settings())); c.quiet()
        assertEquals(1, player.plays); assertNotNull(player.next)
    }
    @Test fun previewPlaysOneRep() {
        val c = control(); c.preview(catalog[0], Settings())
        assertEquals(6500 * 48, player.next!!()!!.size); assertNull(player.next!!()); player.onEnd(true); assertFalse(focus.held); assertIs<SetState.Idle>(c.state.value)
    }

    @Test fun previewsStopForCallsAndUnpluggedHeadphones() {
        for (event in listOf(LiveSetControl::focusLost, LiveSetControl::phoneRings, LiveSetControl::unplugged)) {
            val c = control(); c.preview(catalog[0], Settings()); event(c)
            assertNull(player.next, event.name); assertFalse(focus.held); assertIs<SetState.Idle>(c.state.value)
        }
    }
    /** The sound output broke down in the third rep: that is no finished set. */
    @Test fun lostOutputIsNoFinishedSet() {
        val c = started(); player.ms = 10_500 + 2 * 6000 + 100; player.onEnd(false)
        assertEnded(c, false); assertEquals(2, (c.state.value as SetState.Ended).reps)
    }

    @Test fun headphoneButton() {
        val c = control()
        assertFalse(c.headphoneButton(null)); assertTrue(c.headphoneButton("dip")); assertIs<SetState.Running>(c.state.value)
        assertTrue(c.headphoneButton(null)); assertIs<SetState.Ended>(c.state.value)
        repo.setSettings(Settings(headphoneButton = false)); assertFalse(c.headphoneButton("dip")); assertIs<SetState.Ended>(c.state.value)
    }

    @Test fun pauseNeverStartsASet() {
        val c = control()
        c.headphoneButton("dip", HeadphoneKey.PLAY); assertIs<SetState.Running>(c.state.value)
        repeat(3) { c.headphoneButton("dip", HeadphoneKey.PAUSE); assertIs<SetState.Ended>(c.state.value) }
    }
    @Test fun anEarbudOutAndInWithoutASet() {
        val c = control(); c.preview(catalog[0], Settings())
        c.headphoneButton("dip", HeadphoneKey.PAUSE); assertNull(player.next); assertFalse(focus.held)
        c.headphoneButton("dip", HeadphoneKey.PLAY); assertIs<SetState.Idle>(c.state.value)
    }
    @Test fun anEarbudBackInDoesNotEndASetStartedMeanwhile() {
        val c = started(); c.headphoneButton("dip", HeadphoneKey.PAUSE); c.start("dip")
        c.headphoneButton("dip", HeadphoneKey.PLAY); assertIs<SetState.Running>(c.state.value)
        c.headphoneButton("dip", HeadphoneKey.PLAY); assertIs<SetState.Ended>(c.state.value)
    }
    /** Some buttons send play and pause in turns, whatever the app does. They must not get stuck. */
    @Test fun aButtonThatAlternatesCanStillStart() {
        val c = control(); val states = List(4) { listOf(HeadphoneKey.PAUSE, HeadphoneKey.PLAY)[it % 2] }.map { c.headphoneButton("dip", it); c.state.value is SetState.Running }
        assertEquals(listOf(false, false, false, true), states)
    }
    /** Earbuds send pause when they are taken out and play when they are back in. */
    @Test fun puttingAnEarbudBackInStartsNothing() {
        val c = started(); c.headphoneButton("dip", HeadphoneKey.PAUSE)
        c.headphoneButton("dip", HeadphoneKey.PLAY); assertIs<SetState.Ended>(c.state.value)
        c.headphoneButton("dip", HeadphoneKey.PLAY); assertIs<SetState.Running>(c.state.value)
        c.headphoneButton("dip", HeadphoneKey.PLAY); assertIs<SetState.Ended>(c.state.value)   // some buttons only send play
        c.headphoneButton("dip", HeadphoneKey.PLAY); assertIs<SetState.Running>(c.state.value)
    }

    /** Then the first one counts, as Sounds and the editor show it. */
    @Test fun anotherVoiceInsteadOfTheOneThatIsGone() {
        repo.setSettings(Settings(voice = "gone", cues = Cues.BOTH))
        assertEquals("test", (started(files = TestVoice()).state.value as SetState.Running).settings.voice)
    }

    @Test fun aVoiceThatIsGoneMeansBeeps() {
        repo.setSettings(Settings(voice = "gone", cues = Cues.VOICE))
        val c = started(); assertNull((c.state.value as SetState.Running).settings.voice); assertTrue(generateSequence { player.next!!() }.count() == 10)
    }
    @Test fun aSetWithAVoice() {
        repo.setSettings(Settings(voice = "test", cues = Cues.BOTH))
        started(files = TestVoice()); assertEquals(10, generateSequence { player.next!!() }.count())
    }
}
