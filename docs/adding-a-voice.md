# Adding a voice

A voice is a folder in `tempo/src/main/assets/voice/`. It takes no programming: add the folder, run the unit tests, install the app. The options for voices then appear by themselves.

| Content | File names in `assets/voice/<id>/` | Longest |
| --- | --- | --- |
| 22 cue words | the word in small letters: down, rest, press, hold, back, push, squeeze, open, raise, lower, pull, up, drive, stand, curl, extend, crunch, in, slow, stretch, kick, step (`down.wav`) | 480 ms |
| Numbers 1 to 30 | `n01.wav` to `n30.wav` | 800 ms |
| Phrases | `get_ready.wav`, `two_more.wav`, `last_one.wav`, `done.wav` | 800 ms |
| Name in the menu | `voice.json` with `{"name": "Aggressive"}` | |

All sound files: WAV, 48,000 Hz, mono, 16 bit. The word starts within the first 20 ms, and all files are equally loud.

`./gradlew :tempo:testDebugUnitTest` names every file that is missing, too long or in the wrong format.
