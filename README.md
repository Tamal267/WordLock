# WordLock

**One word before every scroll.** WordLock shows a short vocabulary question before the apps you choose
(Facebook by default). Answer it, read the explanation, and carry on. Active recall beats re-reading notes.

Native Android app: Kotlin + Jetpack Compose. Tested on Android 14.

<p align="center">
  <img src="docs/screenshots/quiz.png" width="23%" alt="Question" />
  <img src="docs/screenshots/correct.png" width="23%" alt="Correct answer with explanation" />
  <img src="docs/screenshots/wrong.png" width="23%" alt="Wrong answer with analysis" />
  <img src="docs/screenshots/setup.png" width="23%" alt="Guided setup" />
</p>

## Features

- **500 vetted MCQs** built from a personal word list: meaning, fill in the blank, synonym, antonym, context.
  Each has one correct answer, three plausible distractors, a Bangla meaning, an example sentence, and a reason
  every wrong option is wrong.
- **Lock any app.** Pick the apps from a searchable list. An accessibility service detects when one opens
  and puts the quiz on top. It only sees event types (app opened, tap, scroll) and never reads screen content.
- **Spaced repetition** (Leitner boxes): words you miss come back sooner, words you know come back later.
- **Animated, polished UI**: staggered cards, shake and pop feedback, confetti, haptics, animated background.
- **Guided setup** that detects each permission automatically and returns you to the app when done.
- **Configurable**: questions per unlock (1-5) and how long an app stays unlocked after a correct answer (always, 1, 5, 15, 30 min). The timer restarts while you keep using the app and the quiz returns after that much inactivity, including after the screen was off.
- **Light**: ~1 MB release APK (R8 + resource shrinking), no network needed.

## Install

Download `WordLock-x.y.z.apk` from the [Releases](../../releases) page, open it, and allow installs from your
browser or file manager. Then follow the in-app setup (two steps: "display over other apps" and the
accessibility service).

> Android 13+ may show a "Restricted setting" message for apps installed outside the Play Store. The setup screen
> explains how to allow it (App info, then the three-dot menu, then "Allow restricted settings").

The release APK is signed with a debug key, so it is for sideloading only.

## Build

Requires JDK 17 and the Android SDK (platform 35).

```bash
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

Signing uses `~/.android/debug.keystore`; create it with `keytool` if you don't have one.

## Project layout

```
app/src/main/java/app/wordlock/
  domain/   models, Leitner scheduler, repository interfaces (the UI depends only on these)
  data/     asset + file implementations, HTTP question source, settings
  lock/     accessibility service, LockActivity (the quiz overlay), permissions
  ui/       theme, quiz screen + components, home, setup, app picker
data/       the source word list and the generated MCQ parts
scripts/    merge_mcq.py validates and merges the MCQ parts into app/src/main/assets/questions.json
```

## Connecting a server

The app is structured so a backend is a drop-in change. Set `API_BASE_URL` in `app/build.gradle.kts`; the server
returns, for `GET {base}/questions?since={version}`:

```json
{ "version": 2, "questions": [ { "id": "q001", "word": "...", "options": ["..."], "answerIndex": 0, "version": 2 } ] }
```

Questions merge by `id` and the higher `version` wins. Call `QuestionRepository.sync()` to pull updates. To sync
progress too, add another `ProgressRepository` implementation; no UI code changes.

## Privacy

No analytics, no ads. Progress is stored locally on the device. The accessibility service reads only the
package name and event type (never text or content).
