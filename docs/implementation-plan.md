# Rep Tempo: implementation plan

> **What was built differently (28 and 29 December 2026)**
>
> - **Sounds:** one clear beep per motion, without a slide in pitch. The beat between them follows the weight; *Falling* was added as a fourth choice. The table in `tempo-design.md` is up to date; the pictures in `screens/` still name the old sounds.
> - **Project:** `Gym_Timer` itself is the project folder, and version 1 is on the branch `version-1` instead of one branch per task.
> - **Left out because nothing needed them:** navigation-compose, `FakeSetControl` and the sound test screen.
> - **Added:** the `WAKE_LOCK` permission, so that the beat goes on with the screen off, and `close()` and `quiet()` in `SetControl`.
> - **Sideways:** the status bar is hidden during a set.
> - **Reps:** every exercise has its own reps and set type. Everything runs until you stop, unless you set a number.
> - **Timers tab:** a custom timer, routines, favorites and tiles replaced the exercise list on 29 December.
> - **Headphones:** pause and stop only ever end a set. The first play after a pause is ignored, because earbuds send it when they are put back in.
> - **Count-in:** three double beeps, because a single one sounded almost like hold.
> - **Release:** `assembleRelease` is shrunk and reads the key from `keystore.properties`; without that file it is signed like a debug version.
> - **Open:** everything that needs a real device and your own signing key, see `tablet-test.md`.

**Goal:** an Android app that times every phase of a rep with beeps that each have one clear meaning, counts the reps, and runs endlessly on request. Voices come after version 1. The app is ready for them, so that adding one means adding a folder of files.

**Test device:** Galaxy Tab S10 FE first. The Galaxy S25 Ultra gets the finished app in Task 16.

**Architecture:** One project with a shared `:design` module and the app module `:tempo`. Plain Kotlin code works out every sound of a set and its exact time. A mixer turns that into one continuous sound stream, and a foreground service plays it. Screens only show where the stream is.

**Tech stack:** Kotlin, Jetpack Compose, kotlinx-serialization, AudioTrack, MediaSession. The app calculates its beeps itself.

**Spec:** Design. Export it as `docs/tempo-design.md` in the project.

## How to work with this plan

### Before Task 1

- [ ] Install the current stable Android Studio with the Android 17 (API 37) SDK and its platform tools.
- [ ] On the Galaxy Tab S10 FE, install all updates. Tap Build number seven times under Settings > About tablet > Software information, then turn on USB debugging.
- [ ] Turn off Auto Blocker on the tablet (Settings > Security and privacy).
- [ ] Connect the tablet by cable and accept the computer. `adb devices` lists it as `device`.
- [ ] Have your gym headphones and your music app ready on the tablet.
- [ ] Export the Design tab as Markdown, for `docs/tempo-design.md`.

### Order of work

*Diagram: Sixteen tasks in eight rounds, up to four side by side (order of work · 16 tasks in 8 rounds)*

A round starts when the round above it is merged. Blue: needs the tablet or phone for itself.\
Round 1\
Round 2\
Round 3\
Round 4\
Round 5\
Round 6\
Round 7\
Round 8\
1 Project\
2 Sound test\
3 The sounds\
4 Exercises\
5 Shared design\
6 Set timing\
7 Storage\
8 Sound mixer\
9 App shell\
10 Playing a set\
11 Exercise list\
12 Tempo editor\
13 Options\
14 Set screens\
15 Tablet tests\
16 Phone

| Task | Needs | Touches |
| --- | --- | --- |
| 1 Project | none | build files, manifest, `domain/Word.kt`, `Design.kt` |
| 2 Sound test on the tablet | 1 | `play/CuePlayer.kt`, `src/debug/` |
| 3 The sounds | 1 | `domain/Sound.kt`, `play/Tones.kt` |
| 4 Exercises and settings | 1 | `domain/Models.kt`, `domain/Catalog.kt` |
| 5 Shared design | 1 | `design/` |
| 6 Timing of a set | 3, 4 | `domain/Timeline.kt` |
| 7 Storage | 4 | `data/` |
| 8 Sound mixer and voice slot | 3, 6 | `play/Voices.kt`, `play/Mixer.kt`, `docs/adding-a-voice.md` |
| 9 App shell | 5, 7 | `MainActivity.kt`, `ui/Nav.kt`, `ui/Host.kt`, `play/SetControl.kt` |
| 10 Playing a set | 2, 7, 8, 9 | `play/` |
| 11 Exercise list | 9 | `ui/exercises/` |
| 12 Tempo editor | 9 | `ui/editor/` |
| 13 Sounds and Settings | 9 | `ui/options/` |
| 14 Countdown and running set | 10 | `ui/run/` |
| 15 Tests on the tablet | all | fixes only |
| 16 Release and phone | 15 | signing |

### Working on one task

1. Create a branch `task-NN-short-name` from `main`.
2. Read the task, its needs and the matching part of the design. Touch only the files the task names.
3. Write the tests, run them and see them fail. Then write the code until they pass.
4. Run all unit tests.
5. Do the tablet check, if there is one.
6. Commit as `Task NN: what it does`, merge into `main` and tick the steps here.

### Working side by side

- Each parallel task gets its own folder: `git worktree add ../tempo-task-NN task-NN-short-name`. In Claude Code that is one session or subagent per task, four at most.
- Tasks of one round never edit the same file. If one has to, it stops and says so.
- There is one tablet. The checks of Tasks 2, 10, 14 and 15 need it for themselves.
- Merge in the order of the task numbers and run all unit tests after every merge.

### When something doesn’t work

After two failed attempts at the same step, stop. Write down the step, the expected and the actual result, and the lines from `adb logcat`. Don’t work around a failed tablet check.

## Global constraints

- Project folder `android-apps`. App module `:tempo`, `applicationId` and package `dev.reptempo.app`, app name “Rep Tempo”. Design module `:design`, package `dev.shared.design`.
- `minSdk 35`, `targetSdk 37`, `compileSdk 37`.
- No `INTERNET` permission, no analytics, no Play services.
- `domain/` imports nothing from `android.*`.
- Phase times are whole numbers of half seconds. Times inside a set are whole milliseconds. No clock and no timer decides when a sound plays; only its place in the stream does.
- Version 1 has no voice. The app never generates speech; a voice is a folder of files in `assets/voice/`.
- Sound format everywhere: 48,000 Hz, mono, 16 bit.
- No option value is written into a screen or a task as a fixed number. Every option from the design’s *All options* lists lives in `Settings` or `Exercise`.
- Only `:design` knows which design is active. Screens use its colours and parts.
- Every screen is one centred column, at most 480 dp wide, that scrolls and works upright and sideways. Buttons are at least 48 dp high.
- All text is English and lives in `res/values/`, one file per group of screens: `strings_exercises.xml`, `strings_editor.xml`, `strings_options.xml`, `strings_run.xml`.
- Limits: lower, lift and count 1 to 20 half seconds; hold 0 to 20; reps 1 to 30; name 1 to 40 characters; cue word at most 480 ms; number or phrase at most 800 ms.
- Unit tests run with `./gradlew :tempo:testDebugUnitTest :design:testDebugUnitTest`. Every task ends with a commit.

## Review focus

These five conditions are most likely to spoil a set. Each has its test in the task named.

1. The screen is off and another app plays music: the beat stays exact (Tasks 2 and 15).
2. Two sounds fall on the same moment, such as the last bell and the next beat: the more important one is heard alone (Task 6).
3. A call comes in, or the headphones disconnect: the set ends and doesn’t start again by itself (Task 10).
4. An exercise is changed while its set runs: the running set stays as it was (Task 10).
5. The saved file is damaged: the app opens with the 40 original exercises (Task 7).

## File map

```
design/src/main/kotlin/dev/shared/design/
  Design.kt            the three names
  Tokens.kt            Tokens, tokensFor, contrast
  DesignTheme.kt       fonts, shapes, active tokens
  DecoShapes.kt        stepped frame, cut corner, rays
  Parts.kt             cards, buttons, rows, switches, steppers, sliders, tab bar, backdrop
tempo/src/main/kotlin/dev/reptempo/app/
  App.kt               builds repo and set control
  MainActivity.kt      the only activity: tabs, editor, set
  domain/Word.kt       the 22 words
  domain/Sound.kt      every kind of sound, and what a voice can say
  domain/Models.kt     Exercise, Settings and all option types
  domain/Catalog.kt    the 40 exercises
  domain/Timeline.kt   every sound of a set with its time
  data/JsonStore.kt    one JSON file, atomic write, backup copy
  data/Repo.kt         exercises and settings
  play/Tones.kt        the beeps as samples
  play/Voices.kt       finds and loads voices, if there are any
  play/Mixer.kt        a section of a set as samples
  play/CuePlayer.kt    one continuous sound stream
  play/SetService.kt   foreground service, notification, headphone button
  play/SetControl.kt   what screens may ask for: start, stop, preview
  play/LiveSetControl.kt   does it, with focus, calls and headphones
  ui/Nav.kt, ui/Host.kt        tabs and routes
  ui/exercises/        exercise list
  ui/editor/           tempo editor, word list
  ui/options/          Sounds and Settings
  ui/run/              countdown and running set
tempo/src/main/assets/voice/    empty in version 1; later one folder per voice
docs/adding-a-voice.md          file names, format and lengths
```

## Round 1

### Task 1: Project

**Files:** create the project `android-apps` with `settings.gradle.kts`, `design/build.gradle.kts`, `tempo/build.gradle.kts`, `tempo/src/main/AndroidManifest.xml`, `App.kt`, `MainActivity.kt` and `docs/tempo-design.md`.

**Produces:** a debug build that opens on the tablet, `class App : Application()`, and the two modules. `:tempo` depends on `:design`.

- [ ] **Step 1:** Create the project with the names and SDK levels from Global constraints. Put enum class Design { SIGNAL, NIGHT, DECO } into design/.../Design.kt and enum class Word with the 22 words into domain/Word.kt: DOWN, REST, PRESS, HOLD, BACK, PUSH, SQUEEZE, OPEN, RAISE, LOWER, PULL, UP, DRIVE, STAND, CURL, EXTEND, CRUNCH, IN, SLOW, STRETCH, KICK, STEP. Run `git init`.
- [ ] **Step 2:** Add dependencies: Compose, navigation-compose, kotlinx-serialization-json with its plugin; for tests kotlin-test and kotlinx-coroutines-test.
- [ ] **Step 3:** Add the manifest entries below and `android:allowBackup="false"`. Create `play/SetService.kt` as an empty service, so the manifest is complete.
- [ ] **Step 4:** Run `./gradlew :tempo:installDebug`. Expected: an empty app named Rep Tempo opens on the tablet.
- [ ] **Step 5:** Commit.

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"/>
<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>

<service android:name=".play.SetService" android:exported="false"
    android:foregroundServiceType="mediaPlayback"/>
```

## Round 2: four tasks side by side

### Task 2: Sound test on the tablet

This is the riskiest part, so it comes first. If the beat isn’t exact here, nothing built on top of it helps.

**Files:** create `play/CuePlayer.kt` and `src/debug/kotlin/dev/reptempo/app/SoundTestActivity.kt` with its own debug manifest; fill `play/SetService.kt` just enough to stay in the foreground.

**Produces:**

```kotlin
class CuePlayer {
    /** Plays the chunks one after the other as one stream. next() runs on the player's own thread; null ends the stream. */
    fun play(next: () -> ShortArray?, onEnd: () -> Unit)
    fun stop()               // silent within 100 ms; onEnd isn't called
    fun positionMs(): Int    // how much has really been heard
    val underruns: Int       // gaps since play()
}
```

- [ ] **Step 1:** Build `CuePlayer` with one `AudioTrack` in `MODE_STREAM`, usage `USAGE_MEDIA`, content type `CONTENT_TYPE_SONIFICATION`, and a buffer of one second. A thread of its own writes 100 ms at a time. `positionMs` uses `getTimestamp`, and `playbackHeadPosition` until the first timestamp exists.
- [ ] **Step 2:** Build the test screen: Start plays a 60 ms tone every 500 ms for 5 minutes, and the screen shows position and `underruns`. Start first starts the service, waits until it is in the foreground, asks for audio focus and then plays. Android 17 silences sound from an app in the background unless such a service was started while the app was visible ([Android Developers](https://developer.android.com/about/versions/17/changes/bg-audio)).
- [ ] **Step 3:** Turn on the strict mode for the test: `adb shell cmd audio set-enable-hardening enable`.
- [ ] **Step 4:** Go through the checks below, first with the speaker, then with your headphones.
- [ ] **Step 5:** Write the results into `docs/sound-test.md` and commit.

| Check | Expected |
| --- | --- |
| Screen on, 5 minutes | `underruns` is 0; at the end the position differs from the wall clock by less than 50 ms |
| Screen off after 10 s, 5 minutes | the same |
| Music plays in your music app | it gets quieter during the test and returns to its volume afterwards |
| First tone with wireless headphones | heard completely, after 500 ms of silence at the start of the stream |
| Headphone button, app visible, music playing in another app | arrives in the activity’s `dispatchKeyEvent` |
| Headphone button, screen off, test running | arrives in the service’s media session |
| Another app opened during the test | the beat goes on |

If a headphone button check fails, note it and go on: the button then works only in the state that passed, and the option’s text in Settings says so. If any other check fails, stop. Try `USAGE_ASSISTANCE_SONIFICATION`, then a two-second buffer, before anything else is built.

### Task 3: The sounds

Every meaning gets one sound that can’t be mistaken for another. The two samples `beeps-bench-press.mp3` and `beeps-pull-up.mp3` show the result.

**Files:** create `domain/Sound.kt` and `play/Tones.kt`; test `play/TonesTest.kt` and `play/SoundSheet.kt`.

**Produces:**

```kotlin
// domain/Sound.kt
sealed interface Say {                                                       // what a voice can say, unused in version 1
    data class Cue(val word: Word) : Say
    data class Number(val n: Int) : Say                                      // 1 to 30
    data object GetReady : Say; data object TwoMore : Say; data object LastOne : Say; data object Done : Say
}
sealed interface Sound {
    data class Beat(val hz: Double, val quiet: Boolean = false) : Sound      // the beat; quiet: during the countdown
    data class CountIn(val hz: Double) : Sound                               // the last three seconds of the countdown
    data class Turn(val fromHz: Double, val toHz: Double) : Sound            // lower, hold, lift
    data class RepDone(val hz: Double) : Sound
    data class Bells(val count: Int, val hz: Double) : Sound                 // 2: two reps left, 1: last rep
    data class SetDone(val hz: List<Double>) : Sound
    data class Spoken(val say: Say) : Sound
}
fun Sound.lengthMs(clipMs: (Say) -> Int): Int
data class VoiceInfo(val id: String, val name: String)                       // folder name, and name from voice.json

// play/Tones.kt
fun tone(sound: Sound): FloatArray                                           // 48,000 Hz, −1 to 1; not for Spoken
```

| Sound | Length | How it is made | Level |
| --- | --- | --- | --- |
| `Beat` | 60 ms | plain sine | 0.64, quiet 0.32 |
| `CountIn` | 150 ms | sine with 0.3 of the 2nd and 0.15 of the 3rd overtone | 0.55 |
| `Turn` | 300 ms | sine with 0.5 of the 2nd and 0.25 of the 3rd overtone, pitch slides evenly by musical step | 0.6 |
| `RepDone` | 180 ms | plain sine: 60 ms, 60 ms pause, 60 ms | 0.45 |
| `Bells` 2 | 420 ms | two strikes of 200 ms with 20 ms between | 0.8 |
| `Bells` 1 | 420 ms | one strike that rings out | 0.8 |
| `SetDone` | 700 ms | three tones of 150, 150 and 400 ms, overtones as in `Turn` | 0.6 |

A bell strike is the sum of three sines at 1, 2.76 and 5.4 times its pitch, with levels 1, 0.45 and 0.2. They fade by e^(−9t), e^(−16t) and e^(−28t). Every tone starts and ends with a 5 ms fade, and the overtones never push it over its level.

- [ ] **Step 1:** Write the failing tests: each sound has its length in samples; its peak is at most its level; first and last sample are 0; the measured pitch of `Beat(1000.0)` is within 1 %; a `Turn` from 1,320 to 880 starts and ends within 3 % of these pitches; `Bells(2)` has two peaks 220 ms apart, `Bells(1)` one.
- [ ] **Step 2:** Implement `Tones.kt` until they pass.
- [ ] **Step 3:** `SoundSheet` is a test that writes each sound as a WAV file to `build/sounds/`, for listening.
- [ ] **Step 4: Understanding test with Matthias.** Play the eight meanings three times in random order, without looking. He names each one. At least 22 of 24 must be right; a sound that is confused twice gets changed, not explained.
- [ ] **Step 5:** Commit.

### Task 4: Exercises and settings

**Files:** create `domain/Models.kt` and `domain/Catalog.kt`; test `domain/ModelsTest.kt` and `domain/CatalogTest.kt`.

**Produces:**

```kotlin
enum class Group { CHEST, SHOULDERS, BACK, LEGS, ARMS, CORE }
enum class FirstMove { LOWER, LIFT }
enum class Cues { BEEPS, VOICE, BOTH }               // version 1 always uses BEEPS
enum class Beat { HALF_SECOND, SECOND, OFF }
enum class Pitch { FOLLOWS_WEIGHT, CLIMBS_TO_TURN, STEADY }
enum class ToneHeight { LOW, MEDIUM, HIGH }          // lowest note 440, 660, 880 Hz; highest is one octave above
enum class Music { TURNED_DOWN, UNCHANGED }

@Serializable data class Exercise(
    val id: String, val name: String, val group: Group, val firstMove: FirstMove,
    val lower: Int, val hold: Int, val lift: Int, val count: Int,        // half seconds
    val lowerWord: Word, val holdWord: Word, val liftWord: Word,         // shown now, spoken later
    val endless: Boolean? = null, val reps: Int? = null,                 // null: as in Settings
    val extraLift: Int = 0,                                              // 0, 1 or 2 half seconds
    val pitch: Pitch? = null, val beat: Beat? = null,                    // null: as in Sounds
    val cues: Cues? = null, val voice: String? = null)                   // for voices, null in version 1

@Serializable data class Settings(
    val pitch: Pitch = Pitch.FOLLOWS_WEIGHT, val toneHeight: ToneHeight = ToneHeight.MEDIUM,
    val beat: Beat = Beat.HALF_SECOND, val lastRepBells: Boolean = true,
    val beatVolume: Int = 50, val signalVolume: Int = 100,               // percent, 10 to 100
    val countdownSec: Int = 10, val newEndless: Boolean = false, val newReps: Int = 8,
    val endlessLimitMin: Int? = 60, val music: Music = Music.TURNED_DOWN,
    val screenOn: Boolean = true, val headphoneButton: Boolean = true, val stopWhenUnplugged: Boolean = true,
    val design: Design = Design.NIGHT, val lastExerciseId: String? = null,
    // used only once a voice exists
    val cues: Cues = Cues.BEEPS, val voice: String? = null, val sayNumbers: Boolean = true, val voiceVolume: Int = 100)

val Exercise.repMs: Int                                  // (lower + hold + lift + count) * 500
fun Exercise.isEndless(s: Settings): Boolean
fun Exercise.repsIn(s: Settings): Int
fun problems(e: Exercise): List<String>                  // empty when it can be saved
val catalog: List<Exercise>                              // the 40 from the design, ids like "bench-press"
```

`Design` is the enum from Task 1.

**Problem texts:** “Give it a name.” (blank) · “Name: 40 characters at most.” · “A phase needs 0.5 to 10 seconds.” · “Reps: 1 to 30.”

For an exercise without a hold in the design, `hold` is 0 and `holdWord` is `HOLD`.

**Tests:**

```kotlin
@Test fun fortyExercises() {
    assertEquals(40, catalog.size); assertEquals(40, catalog.map { it.id }.toSet().size)
    assertEquals(listOf(8, 5, 7, 13, 4, 3), Group.entries.map { g -> catalog.count { it.group == g } })
}
@Test fun everyRepLastsFourToSevenSeconds() = catalog.forEach { assertTrue(it.repMs in 4000..7000, it.name) }
@Test fun loweringIsNeverFasterThanLifting() = catalog.forEach { assertTrue(it.lower >= it.lift, it.name) }
@Test fun benchPress() {
    val b = catalog.first { it.id == "bench-press" }
    assertEquals(listOf(5, 2, 3, 2), listOf(b.lower, b.hold, b.lift, b.count))
    assertEquals(listOf(Word.DOWN, Word.REST, Word.PRESS), listOf(b.lowerWord, b.holdWord, b.liftWord))
    assertEquals(FirstMove.LOWER, b.firstMove); assertEquals(6000, b.repMs)
}
@Test fun allCatalogExercisesCanBeSaved() = catalog.forEach { assertEquals(emptyList(), problems(it), it.name) }
```

More tests: pull-up starts with `LIFT`, deadlift has `count` 3; an empty JSON object reads as `Settings()`; `repsIn` returns 8 for a catalog exercise and 12 when `newReps` is 12; an exercise with `lower` 0, `lift` 21 or `reps` 31 has exactly one problem.

### Task 5: Shared design

**Files:** create `Tokens.kt`, `DesignTheme.kt`, `DecoShapes.kt`, `Parts.kt` and the fonts in `design/src/main/res/font/`; test `TokensTest.kt`.

**Produces:**

```kotlin
data class Tokens(                                    // colours as 0xFFRRGGBB
    val background: Long, val card: Long, val text: Long, val quietText: Long,
    val main: Long, val onMain: Long, val switchOn: Long, val danger: Long,
    val group1: Long, val group2: Long, val group3: Long,
    val phases: List<Long>, val onPhases: List<Long>, // lower, hold, lift, count
    val activeBackground: Long, val activeText: Long, val activeQuiet: Long, val action: Long, val onAction: Long,
    val countdownBar: Long)
fun tokensFor(design: Design): Tokens
fun contrast(a: Long, b: Long): Double                // WCAG contrast ratio
@Composable fun DesignTheme(design: Design, content: @Composable () -> Unit)

// Parts.kt
@Composable fun CardFrame(modifier: Modifier = Modifier, highlighted: Boolean = false, content: @Composable ColumnScope.() -> Unit)
@Composable fun MainButton(text: String, onClick: () -> Unit, icon: ImageVector? = null, enabled: Boolean = true)
@Composable fun OutlineButton(text: String, onClick: () -> Unit)
@Composable fun ActionButton(text: String, icon: ImageVector, onClick: () -> Unit)      // the largest one: Stop
@Composable fun GroupHead(icon: ImageVector, text: String, color: Long)
@Composable fun ValueRow(label: String, value: String, onClick: () -> Unit)
@Composable fun SwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit)
@Composable fun StepperRow(label: String, value: String, onLess: (() -> Unit)?, onMore: (() -> Unit)?, onLabel: (() -> Unit)? = null)
@Composable fun PercentRow(label: String, percent: Int, onChange: (Int) -> Unit)
@Composable fun Choice(options: List<String>, selected: Int, onSelect: (Int) -> Unit)
@Composable fun PickerSheet(title: String, options: List<String>, selected: Int, onPick: (Int) -> Unit, onClose: () -> Unit)
@Composable fun SummaryCard(text: AnnotatedString)
@Composable fun TabBar(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit)
@Composable fun Backdrop(horizon: Float, content: @Composable BoxScope.() -> Unit)      // plain colour, or the sunrise in Deco
@Composable fun BigWord(text: String)                                                    // 116 sp down to 48 sp, one line
@Composable fun Dots(done: Int, total: Int)                                              // bars, or diamonds in Deco
```

| Colour | Signal | Night | Deco |
| --- | --- | --- | --- |
| Background | #F4F5F7 | #0D0F12 | #0C2B27 |
| Card | #FFFFFF | #171A1F | #133A34 |
| Text | #14171C | #F2F4F7 | #F8F1DF |
| Quiet text | #5B6470 | #A3ABB8 | #B4C9C1 |
| Main button, text on it | #14171C, #FFFFFF | #FFB020, #14110A | #E2B95B, #071D1A |
| Switch on | #0B7A4B | #FFB020 | #E2B95B |
| Danger | #B42318 | #FF8A80 | #FFA896 |
| Groups 1, 2, 3 | #1746C9, #4A32C2, #9A2A0A | #5CC8FF, #B8A6FF, #FFB020 | #E2B95B, all three |
| Lower, text on it | #1F5EFF, #FFFFFF | #5CC8FF, #0D0F12 | #E2B95B, #071D1A |
| Hold, text on it | #D4380D, #FFFFFF | #FFB020, #14110A | #F8F1DF, #071D1A |
| Lift, text on it | #6B4EE6, #FFFFFF | #B8A6FF, #0D0F12 | #8FB8AC, #071D1A |
| Count, text on it | #E3E6EB, #14171C | #2A2F37, #F2F4F7 | #24504A, #F8F1DF |
| Running set: background, text | #FFFFFF, #14171C | #FFB020, #14110A | #E2B95B, #071D1A |
| Running set: quiet text | #5B6470 | #4A3606 | #071D1A |
| Stop button, text on it | #D4380D, #FFFFFF | #14110A, #FFB020 | #E2B95B, #071D1A |
| Countdown bar | #DCE0E6 | #D68E08 | #2F645B |

- [ ] **Step 1:** Write the failing test: in each design, `contrast` is at least 4.5 for text and quiet text on background and card, each group colour on card, danger on background, and every “text on it” pair in the table. `contrast(0xFFFFFFFF, 0xFF000000)` is 21.0 within 0.01.
- [ ] **Step 2:** Implement `Tokens.kt` with the table. Expected: the test passes.
- [ ] **Step 3:** Add the fonts Inter, Manrope, Jost and Limelight with their licence texts in `docs/licenses/`. Signal uses Inter, Night Manrope. Deco uses Limelight for titles, names and large numbers, and Jost for the rest.
- [ ] **Step 4:** Build the parts. Signal and Night have corners of 20 to 30 dp. Deco has stepped frames for large parts and cut corners for small ones.
- [ ] **Step 5:** Add a preview of every part in all three designs and compare them with the pictures in the design. Commit.

**Together with the alarm app:** the same module serves both apps. If the alarm app is built later, it moves into this project as module `:app`, and its Task 15 only adds its own ringing parts. If it is built first, this task moves its `ui/theme` here and renames the colours as above.

## Round 3: two tasks side by side

### Task 6: Timing of a set

This task decides every sound and its millisecond. It is plain Kotlin and fully covered by unit tests.

**Files:** create `domain/Timeline.kt`; test `domain/TimelineTest.kt` and `domain/ProgressTest.kt`.

**Consumes:** `Sound`, `Say`, `lengthMs`, `Exercise`, `Settings` and the option types.

**Produces:**

```kotlin
data class Event(val atMs: Int, val sound: Sound)
data class Section(val lengthMs: Int, val events: List<Event>)               // sorted by atMs

fun Exercise.withOptions(s: Settings): Exercise          // no null left in pitch, beat, endless, reps, cues; no voice: cues are BEEPS
fun setSections(e: Exercise, s: Settings, clipMs: (Say) -> Int): Sequence<Section>
fun previewSection(e: Exercise, s: Settings, clipMs: (Say) -> Int): Section
fun setMs(e: Exercise, s: Settings): Int?                // all reps without countdown; null for endless

enum class Stage { LEAD_IN, COUNTDOWN, LOWER, HOLD, LIFT, COUNT, ENDED }
data class Progress(val stage: Stage, val leftMs: Int, val next: Stage?, val rep: Int?, val repPart: Float, val height: Float)
fun progressAt(e: Exercise, s: Settings, ms: Int): Progress
```

**Order of sections**

| Set | Sections |
| --- | --- |
| Counted | 500 ms of silence, countdown, one section per rep. In the last rep a closing part of 1,500 ms replaces the count phase. |
| Endless | 500 ms of silence, one section per rep until `endlessLimitMin` is reached, then a closing part of 1,500 ms |
| Preview | 500 ms of silence and one rep, ending with `RepDone`, in one section |

**Rules**

- **Phases:** `firstMove` LOWER gives lower, hold, lift, count. LIFT gives lift, hold, lower, count. A hold of 0 is left out.
- **Height:** 1 is the top, 0 the bottom. It changes evenly during lower and lift.
- **Notes:** the lowest note `low` is 440, 660 or 880 Hz by `toneHeight`.

| Pitch | Beat | Lower tone | Hold tone | Lift tone |
| --- | --- | --- | --- | --- |
| `FOLLOWS_WEIGHT` | low × 2^height | from low × 2 to low × 4/3 | low × 2^height, flat | from low to low × 3/2 |
| `CLIMBS_TO_TURN` | low × 2^(part of this phase) | as above | as above | as above |
| `STEADY` | low × √2 | as above | low × √2, flat | as above |

- **Beats** come every 500 or 1,000 ms after the start of each phase, never at the start itself. The count phase has them too, the closing part doesn’t.
- **Start of a phase:** a `Turn`.
- **End of a rep**, at the start of its count phase, by reps still to do: 0 `SetDone`; 1 `Bells(1)`; 2 `Bells(2)`; more `RepDone`. Without `lastRepBells`, 1 and 2 also give `RepDone`. Endless always gives `RepDone`, and its closing part starts with `SetDone`.
- **Other notes:** bells at low × 8/3, `RepDone` at the height of the count phase, `SetDone` at low × 4/3, × 5/3 and × 2, `CountIn` at low × 4/3.
- **Countdown of c seconds:** a quiet beat at `low` at every full second from 0, and `CountIn` in the last three seconds.
- **Extra push time:** the lift of the last three reps of a counted set is longer by `extraLift`.
- **Overlaps:** two sounds never sound together. The order of importance is count word, `SetDone`, `Bells`, cue word, `Turn`, `CountIn`, `RepDone`, `Beat`. The less important one is left out.

**With a voice** (built and tested now with made-up clip lengths, unused in version 1):

- VOICE and BOTH speak the cue word instead of the `Turn`. VOICE has no beats and no `RepDone`.
- “Two more” and “Last one” replace the bells. “Done” comes before `SetDone`, which follows 50 ms after the word. Other reps say their number, if `sayNumbers` is on.
- A count word starts at the start of the count phase. If its clip is longer than the phase, it starts earlier, so that it ends with the phase.
- The countdown says “Get ready” at 0 and three, two, one in place of `CountIn`.

**Tests:** `clip` returns 450 for cue words, 700 for numbers and phrases. `bench` and `pushUp` come from the catalog. `rep(n, e, s)` is section n + 1 of a counted set of 8.

```kotlin
@Test fun benchPressRep() {
    val r = rep(1, bench, Settings())
    assertEquals(6000, r.lengthMs)
    assertEquals(listOf(0, 500, 1000, 1500, 2000, 2500, 3000, 3500, 4000, 4500, 5000, 5500), r.events.map { it.atMs })
    assertEquals(listOf(1149.1, 1000.4, 870.9, 758.1, 660.0, 831.5, 1047.7, 1320.0), beatHz(r), 0.1)
    assertEquals(listOf(1320.0 to 880.0, 660.0 to 660.0, 660.0 to 990.0), turns(r), 0.1)
    assertIs<Sound.RepDone>(r.events.first { it.atMs == 5000 }.sound)
}
@Test fun bellsCountTheRepsLeft() {
    val ends = (1..8).map { endSound(rep(it, bench, Settings())) }
    assertTrue(ends.take(5).all { it is RepDone })
    assertEquals(2, (ends[5] as Bells).count); assertEquals(1, (ends[6] as Bells).count); assertIs<SetDone>(ends[7])
}
@Test fun version1NeverSpeaks() = catalog.forEach { e ->
    assertTrue(setSections(e, Settings(cues = Cues.BOTH), clip).none { sec -> sec.events.any { it.sound is Spoken } }) }
@Test fun endlessNeverCounts() {
    val s = setSections(bench.copy(endless = true), Settings(), clip).take(50).toList()
    assertTrue(s.all { sec -> sec.events.none { it.sound is Bells } })
    assertEquals(500, s[0].lengthMs); assertEquals(6000, s[1].lengthMs)
}
@Test fun noSignalIsEverLost() = catalog.forEach { e -> allPitchesAndBeats { s ->
    setSections(e, s, clip).forEach { sec -> assertNoOverlap(sec, clip); assertEveryPhaseHasItsTurn(sec, e) } } }
@Test fun withVoiceALongWordStartsEarlier() {                  // count phase 3500 to 4000
    val r = rep(7, pushUp, Settings(cues = Cues.BOTH, voice = "test"))
    assertEquals(3300, r.events.first { it.sound == Spoken(LastOne) }.atMs)
    assertTrue(r.events.none { it.atMs in 3301..3999 })
}
```

| More tests | Expected |
| --- | --- |
| Pull-up | first `Turn` goes from 660 to 990, the hold tone is 1,320 |
| Back squat | no hold tone; the lift tone comes at 2,500 |
| 2 reps | one bell, `SetDone` |
| 1 rep | `SetDone` |
| `lastRepBells` off, 8 reps | seven times `RepDone`, then `SetDone` |
| Last rep of the bench press | 6,500 ms long, `SetDone` at 5,000, nothing after it |
| `extraLift` 1, bench press, 8 reps | reps 6 and 7 last 6,500 ms, rep 8 lasts 7,000; `setMs` is 49,500 |
| Countdown 10 s | quiet beats at 0 to 6,000, `CountIn` at 7,000, 8,000, 9,000 |
| Countdown 5 s | quiet beats at 0 and 1,000, `CountIn` at 2,000, 3,000, 4,000 |
| Endless limit 15 min, bench press | 150 reps, then the closing part |
| Voice “test”, BOTH, 8 reps | numbers 1 to 5, “Two more”, “Last one”, “Done” |
| `progressAt` 1,500 ms into rep 3 of the bench press | LOWER, 1,000 ms left, next HOLD, rep 3, height 0.4 |
| `progressAt` in endless mode | rep is null |

### Task 7: Storage

**Files:** create `data/JsonStore.kt` and `data/Repo.kt`; tests `data/JsonStoreTest.kt` and `data/RepoTest.kt`; modify `App.kt`.

**Produces:**

```kotlin
class JsonStore<T>(dir: File, name: String, serializer: KSerializer<T>, default: T) {
    fun read(): T          // name.json, else name.bak, else default; never throws
    fun write(value: T)    // write name.tmp and sync it, move name.json to name.bak, move name.tmp to name.json
}
class Repo(dir: File) {
    val exercises: StateFlow<List<Exercise>>     // catalog order with your changes, then your own by name
    val settings: StateFlow<Settings>
    fun save(e: Exercise)                        // only if problems(e) is empty
    fun isOwn(id: String): Boolean
    fun isChanged(id: String): Boolean
    fun reset(id: String)                        // catalog exercise: original values
    fun delete(id: String)                       // own exercise only
    fun copy(id: String): Exercise               // saved, new id, name + " copy"
    fun create(): Exercise                       // saved: "New exercise", CHEST, 2.5 / 0.5 / 1.5 / 0.5 s, down, hold, press
    fun setSettings(s: Settings)
    fun resetSettings()                          // all but lastExerciseId
}
```

The store reads with `Json { ignoreUnknownKeys = true; coerceInputValues = true }`. It decodes each saved exercise on its own, so one unreadable entry doesn’t affect the others. Only changed and own exercises are saved, so better defaults in a later version reach every exercise you haven’t touched.

**Tests** (JUnit `TemporaryFolder`):

- Save, open a new `Repo` on the same folder: all values are back.
- `name.json` holds “xx”: the backup is read. Both hold “xx”: 40 original exercises and `Settings()`, no crash.
- An unknown word in a saved exercise: that exercise gets its original values, the others stay.
- `reset` on a changed exercise gives the catalog values, and `isChanged` is false. `delete` on a catalog exercise does nothing.
- `copy` of the bench press, twice: ids differ, the original stays.
- `resetSettings` keeps `lastExerciseId` and all exercises.

## Round 4: two tasks side by side

### Task 8: Sound mixer and voice slot

**Files:** create `play/Voices.kt`, `play/Mixer.kt` and `docs/adding-a-voice.md`; tests `play/VoicesTest.kt` and `play/MixerTest.kt`; a test voice in `src/test/resources/voice/test/`.

**Consumes:** `Section`, `Sound`, `Say`, `tone`.

**Produces:**

```kotlin
// play/Voices.kt
interface VoiceFiles { fun folders(): List<String>; fun open(path: String): InputStream }   // assets in the app
fun findVoices(files: VoiceFiles): List<VoiceInfo>               // only complete ones; empty in version 1
fun problemsOf(files: VoiceFiles, id: String): List<String>      // missing file, wrong format, too long
fun fileName(say: Say): String                                   // "down", "n07", "last_one"
class VoiceClips(files: VoiceFiles, id: String) {                // loads all 56 at once
    operator fun get(say: Say): ShortArray
    fun ms(say: Say): Int                                        // rounded up
}

// play/Mixer.kt
fun mix(section: Section, s: Settings, voice: VoiceClips?): ShortArray
```

**Rules:** an event at t ms starts at sample t × 48. `beatVolume` applies to `Beat`, `signalVolume` to all other tones, `voiceVolume` to clips.

**What a voice folder contains.** This is fixed now and written into `docs/adding-a-voice.md`:

| Content | File names in `assets/voice/<id>/` | Longest |
| --- | --- | --- |
| 22 cue words | the word in small letters, e.g. `down.wav` | 480 ms |
| Numbers 1 to 30 | `n01.wav` to `n30.wav` | 800 ms |
| Phrases | `get_ready.wav`, `two_more.wav`, `last_one.wav`, `done.wav` | 800 ms |
| Name in the menu | `voice.json` with `{"name": "Aggressive"}` |  |

All files: WAV, 48,000 Hz, mono, 16 bit, the word starts within the first 20 ms.

**Tests:**

- The result has `lengthMs` × 48 samples. An empty section is all zeros.
- A beat at 500 ms: samples 0 to 23,999 are zero, and samples 24,000 to 26,879 aren’t all zero.
- `beatVolume` 10 against 100: the peak is one tenth, within 2 %, and a `Turn` stays as it was. The same the other way round with `signalVolume`.
- One full set of every catalog exercise: no exception, no sample at full scale.
- Without a voice folder `findVoices` is empty, and `mix` works with `voice = null`.
- The test voice consists of 56 short hums of different pitch. `findVoices` finds it. A clip at 2,500 ms sounds from sample 120,000 on, exactly as in its file.
- A copy of the test voice without `n17.wav` isn’t found, and `problemsOf` names this file. A stereo file and a cue word of 600 ms are named too.
- Every folder that lies in `assets/voice/` has no problems. This test protects every voice added later.

### Task 9: App shell

**Files:** create `ui/Nav.kt`, `ui/Host.kt`, `play/SetControl.kt` and one placeholder file for each screen below; modify `MainActivity.kt` and `App.kt`.

**Consumes:** `Repo`, `DesignTheme`, `TabBar`.

**Produces:** the screens’ names and parameters, so that Tasks 11 to 14 fit without touching this file.

```kotlin
interface SetControl {
    val state: StateFlow<SetState>
    fun start(exerciseId: String)              // ends a running set first
    fun stop()
    fun positionMs(): Int
    fun preview(e: Exercise, s: Settings)      // one rep; a new call replaces the old one
    fun hear(sounds: List<Event>)              // for the buttons in the Sounds tab
}
sealed interface SetState {
    data object Idle : SetState
    data class Running(val exercise: Exercise, val settings: Settings) : SetState
    data class Ended(val exercise: Exercise, val reachedTarget: Boolean) : SetState
}

@Composable fun ExercisesScreen(repo: Repo, control: SetControl, openEditor: (String) -> Unit)
@Composable fun EditorScreen(id: String, repo: Repo, control: SetControl, onBack: () -> Unit, openEditor: (String) -> Unit)
@Composable fun SoundsScreen(repo: Repo, control: SetControl, voices: List<VoiceInfo>)
@Composable fun SettingsScreen(repo: Repo)
@Composable fun RunScreen(control: SetControl, onClose: () -> Unit)
```

- [ ] **Step 1:** Build `Host`: one centred, scrolling column of at most 480 dp, with the tab bar Exercises, Sounds, Settings at the bottom.
- [ ] **Step 2:** Routes: the three tabs, `editor/{id}` and the running set. The running set covers everything as long as `state` isn’t Idle, whoever started it. Back during a set asks “Stop this set?”.
- [ ] **Step 3:** The theme follows `settings.design` at once.
- [ ] **Step 4:** Add `FakeSetControl` in `src/debug`: it keeps the time with a clock and makes no sound. `App` uses it until Task 10.
- [ ] **Step 5:** Tablet check: turn the tablet upright and sideways on every tab and switch the design in the saved file; nothing is cut off. Commit.

## Round 5: four tasks side by side

### Task 10: Playing a set

**Files:** create `play/LiveSetControl.kt`; complete `play/CuePlayer.kt` and `play/SetService.kt`; modify `App.kt`; test `play/LiveSetControlTest.kt`.

**Consumes:** `SetControl`, `Repo`, `setSections`, `previewSection`, `findVoices`, `VoiceClips`, `mix`, `CuePlayer`.

**Produces:** `class LiveSetControl(repo: Repo, player: Player, focus: Focus, service: ServiceSwitch) : SetControl`. The three interfaces hide Android, so the rules below are unit tests.

| Event | What happens |
| --- | --- |
| `start` | Copy exercise and settings, start the service, wait until it is in the foreground, ask for focus, play. Save `lastExerciseId`. |
| Music “turned down” | Focus `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`, given back at the end |
| Music “unchanged” | No focus request |
| Focus refused | Play anyway |
| Focus lost, or the phone rings or is in a call | Stop. The set never starts again by itself. |
| Headphones disconnect | Stop, if `stopWhenUnplugged` |
| Target or time limit reached | `Ended(reachedTarget = true)`, service ends |
| `stop`, notification, headphone button | silent within 100 ms, `Ended(reachedTarget = false)`, service ends |
| `start` during a set | ends that set, then starts the new one |
| An option or exercise changes during a set | no effect until the next set |
| `preview` or `hear` during a set | ignored |

**Headphone button**, if the option is on: during a set it stops it. Otherwise, with the app visible, it starts the exercise that is open: the one just finished, else the one in the editor, else the last used one. With the app in the background and no set running, the button belongs to the music app.

- [ ] **Step 1:** Write the failing tests: one per row of the table with fake player, focus and service. Add one for the copy: change the bench press to 4 s lowering during a set; the sections still last 6,000 ms.
- [ ] **Step 2:** Implement `LiveSetControl`. The player asks for one section at a time, and each is mixed at least one section ahead.
- [ ] **Step 3:** Complete the service: type `mediaPlayback`, a silent notification “Bench press” with Stop, and a media session that is active only during a set. Ask for the notification permission at the first start; a refusal changes nothing else.
- [ ] **Step 4:** A listener for the phone’s call state (`AudioManager.addOnModeChangedListener`) covers calls when no focus was requested.
- [ ] **Step 5:** Replace the fake in `App`. Tablet check: bench press with 8 reps and screen off. The closing tones start 57.5 s after Start (0.5 s of silence, 10 s of countdown, 7 reps of 6 s and 5 s of the last one), within 0.3 s, and `underruns` is 0. Commit.

### Task 11: Exercise list

**Files:** fill `ui/exercises/ExercisesScreen.kt`; text in `strings_exercises.xml`.

- [ ] **Step 1:** Top card with the last used exercise, its cues with seconds, reps or “Endless”, seconds per rep, length of the set, and Start. Before the first set it shows the bench press.
- [ ] **Step 2:** Filter All, Chest, Shoulders, Back, Legs, Arms, Core in one row that scrolls sideways. The choice stays until the app is closed.
- [ ] **Step 3:** One row per exercise: name, cues with seconds, start button. Tapping the row opens the editor. Changed exercises carry the small label “changed”.
- [ ] **Step 4:** Plus creates an exercise and opens it. A long press offers Copy, and Delete for your own ones, with a question before deleting.
- [ ] **Step 5:** A search field appears when you pull the list down or tap the magnifier. It finds parts of a name.
- [ ] **Step 6:** Tablet check: from a closed app to the first sound of the last exercise takes two taps, of any other visible one two taps. Commit.

### Task 12: Tempo editor

**Files:** fill `ui/editor/EditorScreen.kt`; create `ui/editor/Summary.kt`; test `ui/editor/SummaryTest.kt`; text in `strings_editor.xml`.

- [ ] **Step 1:** Write the failing tests for `fun summary(e: Exercise, s: Settings): String`:
  - bench press: “Down in 2.5 s, rest for 1 s, press in 1.5 s. Eight reps take 48 s.”
  - squat: “Down in 2.5 s, drive in 1.5 s. Eight reps take 40 s.”
  - pull-up, endless: “Pull in 1.5 s, hold for 0.5 s, down in 2.5 s. One rep takes 5 s, until you stop.”
- [ ] **Step 2:** Summary card and Timing card: the bar with one part per phase, as wide as its time, then a stepper per phase in half seconds. Tapping a word opens the list of 22 words.
- [ ] **Step 3:** Beeps card: pitch and beat. A value that differs from Sounds is highlighted, and “As in Sounds” is always the first choice.
- [ ] **Step 4:** Set card: counted set or endless, and the reps. In endless mode the reps are hidden.
- [ ] **Step 5:** Card “More” below, reached by scrolling: first move, extra push time, and for your own exercises name and muscle group. If a voice exists, also cues and voice. Extra push time is hidden in endless mode.
- [ ] **Step 6:** Every change is saved at once. At a limit the button turns grey. A rep over 8 seconds shows the note “Longer than 8 s: more is not better for growth.” Reset asks once and appears only for a changed exercise.
- [ ] **Step 7:** Hear one rep plays the current values; Start starts the set. Tablet check: change every value once, close the app, open it again; all values are there. Commit.

### Task 13: Sounds and Settings

**Files:** fill `ui/options/SoundsScreen.kt` and `ui/options/SettingsScreen.kt`; create `ui/options/Options.kt`; test `ui/options/OptionsTest.kt`; text in `strings_options.xml`.

**Produces:** `data class Option(val key: String, val choices: List<String>, val needsVoice: Boolean, val read: (Settings) -> Int, val write: (Settings, Int) -> Settings)` and the lists `soundOptions(voices)` and `settingOptions`. The screens draw these lists, so an option added later needs one new line. Options with `needsVoice` are left out while `voices` is empty.

| Sounds | Choices |
| --- | --- |
| Pitch | Follows the weight, Climbs to the turn, Steady |
| Tone height | Low, Medium, High |
| Beat | Every 0.5 s, Every 1 s, Off |
| Bells for the last two | on, off |
| Volume of the beat, volume of the signals | 10 to 100 % in steps of 10 |
| *Only with a voice:* Cues | Beeps, Voice, Both |
| *Only with a voice:* Voice | the names of all voices found |
| *Only with a voice:* Say the rep number | on, off |
| *Only with a voice:* Volume of the voice | 10 to 100 % in steps of 10 |

| Settings | Choices |
| --- | --- |
| Countdown | 5, 10, 15, 20, 30 s |
| New exercise | Endless, 1 to 30 reps |
| Endless stops after | 15, 30, 60 min, Never |
| Music | Turned down, Unchanged |
| Screen stays on, Headphone button, Stop when unplugged | on, off |
| Design | Signal, Night, Deco |

- [ ] **Step 1:** Write the failing tests. For every option and every choice: write it, read it back, same choice. Every field of `Settings` except `lastExerciseId` is changed by at least one option; the test compares field names, so a forgotten option fails it. Without voices, no option with `needsVoice` is listed; with one voice, all four are. The first run shows the defaults from the design.
- [ ] **Step 2:** Build both screens as drawn in the design. The card “What the sounds mean” has eight buttons: Get ready (one quiet beat and three `CountIn`, one per second), Lower, Hold, Lift, Rep done, Two left, Last one, Set done. Each plays its sound with the current settings.
- [ ] **Step 3:** Each change in Sounds plays one rep of the last used exercise, half a second after the last tap. The bells switch plays two bells when it is turned on.
- [ ] **Step 4:** Reset all settings asks once.
- [ ] **Step 5:** Tablet check: change every option, then start a set and hear or see each one take effect. Commit.

## Round 6

### Task 14: Countdown and running set

**Files:** fill `ui/run/RunScreen.kt`; create `ui/run/RunText.kt`; test `ui/run/RunTextTest.kt`; text in `strings_run.xml`.

**Consumes:** `SetControl`, `progressAt`, `Backdrop`, `BigWord`, `Dots`, `ActionButton`.

- [ ] **Step 1:** Write the failing tests for `fun runText(e: Exercise, s: Settings, ms: Int): RunText`, with title, big word, next line and rep line:
  - bench press, 3,500 ms: “Get ready”, “7”, “Then: down”, “8 reps · 48 s”
  - bench press, rep 3, 1,500 ms in: “Down”, “Rest in 1 s”, “Rep 3 of 8”
  - bench press, endless, second rep: rep line “Endless”
  - squat, 2,000 ms into a rep: “Drive in 0.5 s”
- [ ] **Step 2:** Every frame reads `positionMs()` and draws from `progressAt`. The screen has no clock of its own.
- [ ] **Step 3:** Draw the path of the weight as in the design, with a dot per beat, larger dots at the turns and a ball for now. For exercises that start with the lift, the path begins at the bottom.
- [ ] **Step 4:** Countdown, running set and end: at the end “Done” with the number of reps, the large button Again, and Close. After Stop it says “Stopped” instead.
- [ ] **Step 5:** Keep the screen on during a set, if the option is on.
- [ ] **Step 6:** Tablet check in all three designs, upright and sideways: words can be read from 2 metres, and the ball reaches each turn together with its sound on the tablet’s speaker. Commit.

## Round 7

### Task 15: Tests on the tablet

Run these with a release build. Fix what fails, and repeat the whole list after the last fix.

- [ ] Bench press, 8 reps, headphones, music playing, screen off: two short beeps after reps 1 to 5, two bells after rep 6, one bell after rep 7, the rising tones after rep 8.
- [ ] A pull-up set with closed eyes: every start of a pull and of a lowering is clear without looking.
- [ ] Endless for 15 minutes with the screen off: `underruns` is 0, no bells, the time limit ends it.
- [ ] Join an endless set in the middle: the next long tone is clear enough to start on.
- [ ] All 40 exercises: hear one rep of each and compare the order of the sounds with the design.
- [ ] Each option once from its first to its last choice.
- [ ] **The voice slot works:** copy the test voice into `assets/voice/` and install. Without any other change the four voice options appear, and a set plays with the hums in place of the long tones and bells. Remove it again: the options are gone, and the app plays beeps.
- [ ] A timer or alarm goes off during a set; a video starts in another app; the headphones are switched off.
- [ ] Close the app from the overview during a set: the set ends, no notification stays.
- [ ] Restart the tablet: all exercises and options are there.
- [ ] Largest font size and largest display size of the tablet: nothing is cut off, every button can be reached.
- [ ] Three real training sessions, with a note of every moment you had to look at the screen.

## Round 8

### Task 16: Release and phone

- [ ] **Step 1:** Create a signing key: `keytool -genkeypair -v -keystore rep-tempo.jks -alias tempo -keyalg RSA -keysize 4096 -validity 10000`. Keep the file and its password outside the repo, with a backup. Without them no later version can be installed over this one.
- [ ] **Step 2:** Add a `release` signing config that reads a git-ignored `keystore.properties`. Run `./gradlew :tempo:assembleRelease`.
- [ ] **Step 3:** On the Galaxy S25 Ultra, turn on USB debugging and turn off Auto Blocker. Run `adb install -r tempo/build/outputs/apk/release/tempo-release.apk`. Turn both back.
- [ ] **Step 4:** On the phone, repeat the first three checks of Task 15 with your gym headphones. Then have someone call you during a set: it stops and stays stopped.
- [ ] **Step 5:** Put the phone into your pocket for a full set: no touch changes anything while the screen is off.
- [ ] **Step 6:** Train with it for one week, then change the default timings that don’t suit you. Tag the commit `v1.0`.

## After version 1: adding a voice

No code changes. One voice takes these steps:

1. Choose the source and make one test sentence and five words with it: “Down”, “Rest”, “PRESS!”, “Two more”, “LAST ONE!”. Go on only if Matthias likes them.
2. Make all 56 clips from `docs/adding-a-voice.md`. Cut the silence, bring them to the same loudness, and save them in the required format.
3. Put the folder with its `voice.json` into `assets/voice/`.
4. Run the unit tests. They name every file that is missing, too long or in the wrong format.
5. Listen to all clips once in the app, then install the new version over the old one. Exercises and options stay.

| Source | For | Against |
| --- | --- | --- |
| ElevenLabs | Has directions such as `[shouts]` in the text ([guide](https://elevenlabs.io/blog/v3-audiotags)) | Commercial use needs a paid plan ([terms](https://elevenlabs.io/docs/help-center/legal/can-i-publish-the-content-i-generate-on-the-platform.md)) |
| Your own voice or a friend’s | Really shouted, no licence | About an hour of recording in a quiet room |
| A professional speaker | Best quality | Costs money, takes longer |

Kokoro, the free generator from the first samples, is ruled out: it sounded unnatural and can’t shout.

## Where each part of the design is built

| Design | Tasks |
| --- | --- |
| Timing, holds, extra push time | 4, 6 |
| One clear sound per meaning, pitch, tone height | 3, 6, 8 |
| Countdown, bells, closing tones | 3, 6, 14 |
| Endless mode and its limit | 6, 10, 12 |
| Prepared for voices | 3, 6, 8, 13, 15 |
| 40 exercises, own exercises, reset | 4, 7, 11, 12 |
| All options | 4, 12, 13 |
| Screen off, music, calls, headphones | 2, 10, 15 |
| Signal, Night, Deco | 5, 9 |
