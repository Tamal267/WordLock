# WordLock

Kotlin + Jetpack Compose app. Opening Facebook first shows a vocabulary MCQ; answer it (with an explanation) and continue.

## Build / install
```
export JAVA_HOME=~/development/jdk17 ANDROID_HOME=~/development/android-sdk
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```
Phone: enable Developer options -> USB debugging, or copy the APK over and open it.

## Layout
- `domain/` models, Leitner scheduler, repository **interfaces** (UI depends only on these)
- `data/` asset + file implementations, `QuestionRemoteSource` (HTTP), settings
- `lock/` accessibility service (detects Facebook), `LockActivity` (the quiz overlay)
- `ui/` theme, quiz screen + components, home screen
- `data/mcq_part_*.json` -> `scripts/merge_mcq.py` -> `app/src/main/assets/questions.json`

## Connecting a server
Set `API_BASE_URL` in `app/build.gradle.kts`. The server returns, for `GET {base}/questions?since={version}`:
`{"version": 2, "questions": [ ...same Question objects as assets/questions.json... ]}`.
Questions merge by `id`; the higher `version` wins. Call `QuestionRepository.sync()` (e.g. from `AppContainer.warmUp`).
To sync progress too, add a second implementation of `ProgressRepository` - nothing in the UI changes.
