# Test on the tablet and the phone

Everything here needs a real device, headphones and your ears. What needs no ears or hands is already tested. On an emulator: every screen, option and design, calls, other timers and unplugging. On the Tab S10 FE: the Timers tab, headphone keys, the notification, and a 15-minute set with the screen off, which stayed exactly on time.

## Before you start

1. **Make your own signing key once.** Do this before you put in real training data: a version with a new key can't be installed over one with the old key, so you would have to uninstall first and lose your changes. In PowerShell, in the project folder:

   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$HOME\rep-tempo.jks" -alias tempo -keyalg RSA -keysize 4096 -validity 10000
   ```

   It asks for a password. Then create `keystore.properties` in the project folder (Git ignores it):

   ```
   storeFile=C:/Users/<you>/rep-tempo.jks
   storePassword=<password>
   keyAlias=tempo
   keyPassword=<password>
   ```

   Write a backslash in the password twice (`\\`). Keep a copy of the key file and the password somewhere safe.
2. Build with `./gradlew :tempo:assembleRelease`. The app is then in `tempo/build/outputs/apk/release/tempo-release.apk`.
3. On the tablet: turn on USB debugging, turn off Auto Blocker, and run `adb install -r` with that file.
4. If an older test version is installed, uninstall it first.

## Listen

- [ ] Sounds tab: lower, hold and lift can be told apart at once. Nothing sounds harsh.
- [ ] The soft beat falls while you lower and rises while you lift. Try Rising, Falling and Steady too.
- [ ] Bells and the closing melody can be heard over your music.
- [ ] A pull-up set with closed eyes: every start of a pull and of a lowering is clear.
- [ ] Join an endless set in the middle: the next signal is clear enough to start on.

## Headphones, music, calls

- [ ] Wireless headphones: the first beep is complete.
- [ ] Their button starts a set while the app is open, and stops it with the screen off.
- [ ] The same while a music app is playing. Android gives the button to the app that played last, so starting may go to the music app. Stopping must work.
- [ ] Take an earbud out and put it back in, during a set and without one: no set starts by itself. If your button has to be pressed twice after stopping a set, that is this protection.
- [ ] Music gets quieter during a set and louder again afterwards.
- [ ] A video starts in another app: the set stops and stays stopped.
- [ ] Headphones switched off during a set: it stops.
- [ ] Someone calls: the set stops and stays stopped. If the phone only vibrates, it may stop only once you answer.

## Watch

- [ ] The ball reaches each turn together with its sound (on the speaker; wireless headphones are always a little late).
- [ ] The big word can be read from the bench.
- [ ] A full set with the phone in your pocket: nothing changes by touch.

## Train

- [ ] Three real sessions. Note every moment you had to look at the screen.
- [ ] After a week, change the default timings that don't suit you, and tag the version `v1.0`.
