# Rep tempo app: goals and design

Dec 28, 2026 · @Matthias

## What we want to achieve

You start a set, put the phone down, and the sound does the counting. It tells you when to lower, when to hold and when to push, and how many reps you have done.

**Platform:** Android only. First tests on the Galaxy Tab S10 FE, daily use on the Galaxy S25 Ultra.

### Version 1 must do this

- Time every phase of a rep: lowering, hold, lifting, and the short pause before the next rep.
- Mark each turning point with a sound that differs from the beat, so you can train with your eyes closed.
- Come with 40 exercises whose timings and cue words are already set, all of them changeable.
- Give every moment its own sound, so you know what to do without a voice.
- Tell you every change of direction with one clean, unmistakable sound.
- Count the reps, ring bells before the last two and end the set at your target.
- Keep the beat with the screen off and with music playing.
- Look like the alarm app, in Signal, Night and Deco.
- Run endlessly without counting, so you can join the beat whenever you like.
- Be ready for spoken cues. A voice comes after version 1 and only needs its sound files added.

### Left out on purpose

- Logging weights, planning workouts and timing the rest between sets. Hevy already does that for you.
- Measuring your real movement with the camera, a watch or a sensor. The app sets the beat and doesn’t check whether you keep it.
- iPhone, accounts, cloud and internet access.

### It has failed if

- You have to look at the screen during a set.
- A beep comes audibly late or the beat drifts.
- You need more than three taps from opening the app to the first beep of a saved exercise.
- You can’t hear the cues over your music.

## What research says about tempo

No study gives one best tempo per exercise. Research sets a wide safe range, and inside it the exact seconds are a practical choice. That is why every timing can be changed.

| Finding | What the app does with it |
| --- | --- |
| Reps of 2 to 8 seconds in total build muscle about equally well ([Androulakis Korakakis 2023](https://doi.org/10.3390/jfmk9010009)). | All 40 defaults last 4 to 7 seconds per rep. The editor warns above 8. |
| Slower and faster reps gave nearly the same growth across 14 studies, with a trivial lean towards faster ([Enes 2025](https://doi.org/10.1519/JSC.0000000000005302), not read in full). | No default is extremely slow. |
| Lowering for 3 to 6 seconds may bring trained people equal or slightly more strength than 2 seconds or less. For growth the result is unclear ([Amdi 2025](https://doi.org/10.1080/02640414.2025.2535198)). | Lowering is 2 to 3 seconds almost everywhere. |
| A slower lowering with a faster lift looks most favourable, but the evidence is not conclusive ([Wilk 2021](https://doi.org/10.1007/s40279-021-01465-2)). | Lowering is always at least as long as lifting. |
| The heavier the bar, the slower it rises. In ten trained men a bench press took 0.9 seconds to push at 70 %, 1.1 at 80 % and 1.4 at 90 % of their maximum ([Trybulski 2022](https://doi.org/10.5114/biolsport.2022.106160)). | Presses get 1.5 seconds to push, so a hard rep still fits the beat. |
| The 2026 position stand of the American College of Sports Medicine found no consistent effect of time under tension on strength or growth ([Currier 2026](https://doi.org/10.1249/MSS.0000000000003897)). | The app promises a steady beat, not more muscle. |

**A fixed beat costs reps.** Beginners who trained one leg at a fixed 4 seconds per rep managed about 24 reps per session, against 35 at their own pace. Both legs gained the same strength and size after 8 weeks ([Chaves 2020](https://doi.org/10.7717/peerj.8697)). Expect a slightly lower weight or fewer reps in the first weeks. In return, every set becomes comparable with the last one.

**Holds come from practice, not from studies.** I found no study that compares hold lengths exercise by exercise. Those defaults follow coaching guides: [The Workout Mag](https://theworkoutmag.com/training-guide/tempo-workout-guide-strength-hypertrophy) and [Fitness Volt](https://fitnessvolt.com/slow-vs-fast-reps/) for single exercises, [NASM](https://www.nasm.org/resource-center/blog/training/tempo-training-using-lifting-tempo-to-drive-adaption) for the overall ranges.

The studies were found through PubMed and web search.

## How a set runs

A signal tells you to change direction: one long low beep to lower, one short middle beep to hold, one long high beep to lift. They are the same in every exercise. Soft beeps every half second tell you how far along you are.

*Diagram: Signals mark the turns, short beeps keep the beat (one bench press rep · 4 phases, a beep every half second)*

One bench press rep, 6 seconds. The line is the height of the bar.\
arms\
chest\
lower 2.5 s\
hold 1 s\
push 1.5 s\
pause 1 s\
meaning\
Lower\
Hold\
Lift\
Rep done\
seconds\
short beep\
signal\
three quick ticks, rep done

1. Pick the exercise. The app shows its saved timing and your last rep target.
2. Press **Start**, or the button on your headphones while the app is open. A countdown of 10 seconds gives you time to settle in. Three double beeps count you in.
3. The first signal starts rep one. For exercises that begin with the lift, such as pull-ups, that is the high beep for pull.
4. Three quick ticks close each rep. When two reps are left you hear two bells instead, and before the final one a single bell.
5. At your target three rising tones end the set, and the app stops.

**Endless mode** has no rep target and no countdown. The beat starts at once and runs until you stop it or the time limit from Settings is reached, so you can join at any signal. The app can’t know when you joined. It therefore doesn’t count and never rings the bells.

**When a rep takes longer than the beat,** finish it at your own speed and ignore the sound. You can rejoin at the next signal. If this happens often, turn on *Extra push time*: the last three reps of a counted set then get 0.5 or 1 second more for the lift.

## What each sound means

Version 1 works with beeps alone. Each sound differs in more than one way (length, height, number of tones), so you don’t have to compare pitches to understand it.

### The sounds

| Meaning | Sound | How to remember it |
| --- | --- | --- |
| Get ready | a quiet beep every second, then three louder double beeps | like the start of a race |
| Lower now (eccentric) | one long, low beep (0.4 s) | low: down |
| Hold now (pause) | one short, middle beep (0.2 s) | in between: stay |
| Lift now (concentric) | one long, high beep (0.4 s) | high: up |
| Keep going | short, soft beep every 0.5 s | the beat |
| Rep done | three quick ticks |  |
| Two reps left | two bells | as many bells as reps |
| Last rep | one bell | as many bells as reps |
| Set done | three rising tones, the last one held |  |

In endless mode every rep ends with the three quick ticks. Two sounds never play at the same time: if they meet, the one that tells you more is heard.

The Sounds tab has a button for each meaning, so you can learn them in a minute.

### Hearing the turning point coming

Four pitch options, for all exercises or for a single one:

- **Follows the weight** (default): the beeps get lower as the weight goes down and higher as it goes up. The lowest note is always the bottom and the highest is always the top, so after a few sets you know both by ear.
- **Rising:** the beeps rise until the next turning point, whichever way the weight moves, then start low again.
- **Falling:** the same the other way round, falling until the next turning point.
- **Steady:** every beep has the same pitch. Only the signals stand out.

### Spoken cues, after version 1

The first voice samples sounded unnatural and not aggressive, so they are out. The voice gets chosen later, with another generator or a real recording. Until then the app is prepared as follows:

- **A voice is a folder** with 56 sound files: 22 cue words, the numbers 1 to 30, and “Get ready”, “Two more”, “Last one” and “Done”. File names, format and maximum length are fixed now.
- **Adding it takes no programming.** The folder goes into the project and the app is installed again. Any number of voices fits, such as a normal and an aggressive one.
- **The options appear by themselves:** beeps, voice or both, which voice, spoken rep numbers, and the volume of the voice. As long as there is no voice, the app doesn’t show them.
- **The timing already knows the words.** A spoken cue takes the place of its signal. “Two more” and “Last one” take the place of the bells.

## The 40 exercises

These are starting values. They cover every exercise in your four Hevy routines. You can change every number, word and target, copy an exercise, or add your own.

Read the cues from left to right: that is their order in a rep. The words are what the screen shows, and what a voice will say later. The sounds are the same for all exercises. *Count* is the short pause at the end of a rep, where you hear that it is done.

### Chest

| Exercise | You start with | Cues in order, with seconds | One rep |
| --- | --- | --- | --- |
| Bench press, barbell | arms straight | down 2.5 · rest 1 · press 1.5 · count 1 | 6 s |
| Incline bench press, barbell | arms straight | down 2.5 · rest 1 · press 1.5 · count 1 | 6 s |
| Dumbbell bench press | arms straight | down 2.5 · hold 0.5 · press 1.5 · count 0.5 | 5 s |
| Incline dumbbell press | arms straight | down 2.5 · hold 0.5 · press 1.5 · count 0.5 | 5 s |
| Chest press machine, flat or incline | handles at the chest | press 1.5 · hold 0.5 · back 2.5 · count 0.5 | 5 s |
| Push-up | arms straight | down 2 · hold 0.5 · push 1 · count 0.5 | 4 s |
| Dip | arms straight | down 2.5 · hold 0.5 · push 1.5 · count 0.5 | 5 s |
| Cable fly | arms open | squeeze 1.5 · hold 1 · open 2.5 · count 0.5 | 5.5 s |

### Shoulders

| Exercise | You start with | Cues in order, with seconds | One rep |
| --- | --- | --- | --- |
| Military press, barbell | bar at the shoulders | press 1.5 · hold 0.5 · down 2 · count 0.5 | 4.5 s |
| Dumbbell shoulder press | weights at the shoulders | press 1.5 · hold 0.5 · down 2.5 · count 0.5 | 5 s |
| Lateral raise, cable or dumbbell | arms down | raise 1 · hold 0.5 · lower 2.5 · count 0.5 | 4.5 s |
| Reverse fly | arms in front | open 1 · hold 0.5 · back 2 · count 0.5 | 4 s |
| Face pull | arms straight | pull 1 · squeeze 1 · back 2 · count 0.5 | 4.5 s |

### Back

| Exercise | You start with | Cues in order, with seconds | One rep |
| --- | --- | --- | --- |
| Pull-up or chin-up | hanging | pull 1.5 · hold 0.5 · down 2.5 · count 0.5 | 5 s |
| Lat pulldown | arms up | pull 1.5 · hold 0.5 · up 2.5 · count 0.5 | 5 s |
| Seated cable row | arms straight | pull 1 · squeeze 1 · back 2.5 · count 0.5 | 5 s |
| Barbell row | bar hanging | pull 1 · hold 0.5 · down 2 · count 0.5 | 4 s |
| One-arm dumbbell row | arm hanging | pull 1 · hold 0.5 · down 2.5 · count 0.5 | 4.5 s |
| Machine or chest-supported row | arms straight | pull 1 · squeeze 1 · back 2.5 · count 0.5 | 5 s |
| Shrug | shoulders low | up 1 · squeeze 1 · down 2 · count 0.5 | 4.5 s |

### Legs and lower back

| Exercise | You start with | Cues in order, with seconds | One rep |
| --- | --- | --- | --- |
| Back squat | standing | down 2.5 · drive 1.5 · count 1 | 5 s |
| Goblet squat | standing | down 3 · hold 0.5 · up 1.5 · count 0.5 | 5.5 s |
| Leg press | legs almost straight | back 2.5 · hold 0.5 · push 1.5 · count 0.5 | 5 s |
| Bulgarian split squat | standing | down 2.5 · hold 0.5 · drive 1.5 · count 0.5 | 5 s |
| Walking lunge | standing, step during the count | down 2 · up 1 · count 1 | 4 s |
| Deadlift | bar on the floor | pull 2 · stand 0.5 · down 2 · count 1.5 | 6 s |
| Romanian deadlift | standing | down 3 · hold 0.5 · up 1.5 · count 0.5 | 5.5 s |
| Hip thrust | hips low | drive 1 · squeeze 1 · down 2 · count 0.5 | 4.5 s |
| Leg extension | knees bent | up 1 · squeeze 1 · down 2.5 · count 0.5 | 5 s |
| Leg curl | legs straight | curl 1 · hold 0.5 · back 3 · count 0.5 | 5 s |
| Nordic curl | kneeling upright | down 4 · push 2 · count 1 | 7 s |
| Calf raise | heels low | up 1 · squeeze 1 · down 2 · count 1 | 5 s |
| Back extension | body bent | up 1.5 · hold 1 · down 2.5 · count 0.5 | 5.5 s |

### Arms

| Exercise | You start with | Cues in order, with seconds | One rep |
| --- | --- | --- | --- |
| Biceps curl, cable, dumbbell or bar | arms straight | curl 1 · hold 0.5 · down 2.5 · count 0.5 | 4.5 s |
| Incline or preacher curl | arms straight | curl 1 · hold 0.5 · down 3 · count 0.5 | 5 s |
| Triceps pushdown | elbows bent | push 1 · hold 0.5 · up 2 · count 0.5 | 4 s |
| Overhead triceps extension or skull crusher | elbows bent | extend 1 · hold 0.5 · lower 2.5 · count 0.5 | 4.5 s |

### Core

| Exercise | You start with | Cues in order, with seconds | One rep |
| --- | --- | --- | --- |
| Hanging leg raise | hanging | up 1 · hold 0.5 · down 2.5 · count 0.5 | 4.5 s |
| Cable crunch | upright | crunch 1.5 · squeeze 1 · up 2 · count 0.5 | 5 s |
| Pallof press | hands at the chest | push 1 · hold 2 · in 1 · count 0.5 | 4.5 s |

### Why some of them differ

- **Bench press:** the full second on the chest is your own rhythm. It also takes away the bounce.
- **Deadlift:** lowering stays at 2 seconds, because a slow deadlift negative loads the lower back for longer ([The Workout Mag](https://theworkoutmag.com/training-guide/tempo-workout-guide-strength-hypertrophy)). The bar rests on the floor for 1.5 seconds so you can brace again.
- **Back squat:** no pause at the bottom, so you drive up straight away. You can add one.
- **Rows, hip thrusts and leg extensions:** a full second of squeeze at the top.
- **Calf raises:** a full second in the stretch at the bottom.
- **Nordic curl:** the lowering is the exercise, so it gets 4 seconds. The hands push you back up.

## Screens

The app has three tabs: Exercises, Sounds and Settings. These four screens carry a workout. Colours, fonts and shapes are the ones from the alarm app, and you switch between Signal, Night and Deco in Settings.

- **Exercises:** your last exercise sits on top with a large Start button, so the next set is one tap away. Below it, filter by muscle group and start any other exercise directly. Tap its name to edit it.
- **Tempo editor:** one sentence sums up the timing. The bar shows how long each phase takes compared with the others. *Hear one rep* plays your setting straight away. At the bottom you choose between a counted set and endless.
- **Running set:** the current cue is readable from the bench. The line draws the path of the weight, with a dot for every beep. Stop is the largest button. After the last rep the screen says “Done” and offers Again and Close.
- **Countdown:** ten seconds to settle in, with the first cue already named. Endless mode skips this screen and shows “Endless” where the running set shows the rep number.

All eighteen screens are on the [design canvas](https://claude.ai/artifact/FgSxTNa8tjKcTJgRzNvNge), where you can zoom in and comment.

*Image: Signal design: exercise list, tempo editor, countdown showing 7, running set showing Down*

Signal: exercises, tempo editor, countdown, running set

*Image: Night design: the same four screens in black and amber*

Night (default): the same four screens

*Image: Deco design: the same four screens in dark green and brass*

Deco: the same four screens

## Settings, devices and technology

### All options

Everything can be changed in the app. A change counts from the next set. The options sit in three places: the tempo editor for one exercise, the Sounds tab and the Settings tab.

**In the tempo editor, for one exercise**

| Option | Choices | Default |
| --- | --- | --- |
| Lower, lift and count time | 0.5 to 10 s in half-second steps | see the exercise tables |
| Hold time | 0 to 10 s in half-second steps | see the exercise tables |
| First move | lower, lift | see the exercise tables |
| Word shown for each phase | one of 22 words | see the exercise tables |
| Set type | counted set, endless | counted set |
| Reps | 1 to 30, counted set only | 8, then your last value |
| Extra push time in the last 3 reps | off, 0.5 s, 1 s | off |
| Pitch, beat | as in Sounds, or its own value | as in Sounds |
| Name and muscle group | free, for your own exercises |  |

*Reset* brings back the original values of one exercise.

**In the Sounds tab, for all exercises**

| Option | Choices | Default |
| --- | --- | --- |
| Pitch of the beeps | follows the weight, rising, falling, steady | follows the weight |
| Tone height | low, medium, high | medium |
| Beat | every 0.5 s, every 1 s, off | every 0.5 s |
| Bells for the last two reps | on, off | on |
| Volume of the beat | 10 to 100 % | 50 % |
| Volume of the signals | 10 to 100 % | 100 % |

Signals are all sounds except the beat. Once a voice is added, four more options appear here: beeps, voice or both; which voice; spoken rep numbers; volume of the voice.

Each change here plays a short example.

**In the Settings tab**

| Option | Choices | Default |
| --- | --- | --- |
| Countdown before a counted set | 5, 10, 15, 20, 30 s | 10 s |
| New exercise starts with | endless, or 1 to 30 reps | 8 reps |
| Endless stops after | 15, 30, 60 min, never | 60 min |
| Music during a set | turned down, unchanged | turned down |
| Screen stays on during a set | on, off | on |
| Headphone button starts and stops | on, off | on |
| Stop when headphones are unplugged | on, off | on |
| Design | Signal, Night, Deco | Night |

*Reset all settings* resets Sounds and Settings. Your exercises stay as they are.

*Image: The Sounds tab with a button for each sound, and the Settings tab, in Signal, Night and Deco*

Sounds (top) and Settings (bottom) in the three designs

### Devices

| Device | Role | What to watch |
| --- | --- | --- |
| Galaxy Tab S10 FE | first tests | Content stays in a centred column, as in the alarm app. |
| Galaxy S25 Ultra | daily use | Test with your headphones and your music app, screen off. |

Wireless headphones play every sound slightly late. All cues are late by the same amount, so the rhythm stays exact. Only the picture runs a little ahead of the sound.

### Keeping the beat exact

| Way to build it | Good | Bad |
| --- | --- | --- |
| Prepare the sound of the coming reps in advance and play it as one continuous stream (recommended) | The beat can’t drift or stutter, even with the screen off | Changes count from the next set, not during one |
| Start each beep with a timer | Simple | Android may delay single beeps while it saves power |
| Ready-made sound file per exercise | Very simple | Every change of timing needs a new file |

The continuous stream also keeps wireless headphones awake, so they don’t swallow the first beep. While a set runs, Android shows a small notification with a stop button. In endless mode, new reps are added to the stream as it plays.

### Reused from the alarm app

- The three designs with their colours, fonts, shapes, buttons, cards and value rows.
- The settings screen, the storage for your data and the centred column on the tablet.
- The way the app gets onto your devices by cable.

It becomes its own app. Both apps take the design from one shared part of the project, so a colour changed there changes in both. Whichever app is built first creates that shared part.

### Existing apps

[Tempo Timer](https://play.google.com/store/apps/details?id=com.alfiepagedev.tempo_counter&hl=en) on Google Play already counts four phases aloud and lets you choose the first one. In its reviews, one user reports that the voice stops when the screen turns off, and calls it robotic. Its page mentions no ready-made exercise timings, no changing pitch and no signal for the last reps. If you want to know whether you like training to a beat at all, try it for one session before we build.

## Settled choices

The implementation plan builds on these decisions.

| Question | Decision |
| --- | --- |
| Sound of version 1 | Beeps only, one clear sound per meaning. One beep per motion, without any slide in pitch; the soft beat follows the weight |
| Voices | After version 1. The app is prepared; a voice only needs its files added |
| Start of a counted set | 10 seconds of countdown |
| Last two reps | Two bells, then one bell, only in a counted set |
| Endless mode | Starts at once, no counting, join at any time |
| Language of the words | English |
| Extra push time in the last reps | Off, can be turned on per exercise |
| Exercises | The 40 in the tables |
