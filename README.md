# Benchmate

**Turn a manual into hands-on practice — and keep coaching trainees when there is no signal.**

Benchmate is a Kotlin Multiplatform app for technical schools and workshops. A teacher pastes a procedure from a
manual; Gemini in the cloud turns it into an interactive practice (checklists, ordering, dials, press-and-hold). When a
trainee makes a mistake, Gemini Nano on the phone writes a short hint — offline, in about a second.

Built for **#BuildHybridAI 2026** (Firebase AI Logic hybrid inference). License: MIT (see `LICENSE`).

## How it uses Firebase AI Logic at runtime

| Job | Where it runs | Why |
|---|---|---|
| **Authoring**: manual text → practice JSON | Cloud, `gemini-3.5-flash`, JSON response schema | Long context, structured output |
| **Coach**: engine facts → one short hint | On device, Gemini Nano via `firebase-ai-ondevice` (`InferenceMode.PREFER_ON_DEVICE`); cloud `gemini-3.5-flash-lite` when the phone has no Nano | Private, offline, ~1 s |
| **Fallback** | No model: rule-based text from the engine | Always available |

- The engine grades; the model never does. The coach receives the engine's facts (wrong items, direction of the
  error, the author's explanation) and a guard rejects any hint that does not name what the engine found, copies the
  panel, praises, or points the wrong way.
- Authoring output is mapped to the app's own format, steps not grounded in the manual are dropped, and the result is
  validated by the same engine that runs every bundled kit. The teacher reviews it before practising; it is saved on
  the device.
- Code: `androidApp/src/main/kotlin/io/github/me7aben/knack/android/coach/` (`FirebaseHintCoach`,
  `FirebaseProcedureAuthor`, `FirebaseSetup`) behind interfaces in `shared/src/commonMain/kotlin/.../coach/` and
  `.../authoring/`. Android only for now; iOS and desktop run the same engine and UI without AI.
- App Check is enabled (debug provider in debug builds).

## Run it

Requirements: Android Studio / JDK 17+, an Android device. For Gemini Nano: a phone with Google AICore and Nano
(tested on a Galaxy Z Flip7, `nano-v4-fast`); any other phone or emulator uses the cloud.

1. Create a Firebase project, add an Android app `io.github.me7aben.knack`, enable Firebase AI Logic (Gemini
   Developer API) and App Check.
2. Add to `local.properties` (never commit it):
   ```
   KNACK_FIREBASE_APP_ID=1:...:android:...
   KNACK_FIREBASE_API_KEY=...
   KNACK_FIREBASE_PROJECT_ID=...
   ```
3. `./gradlew :androidApp:installDebug`, open the app once, copy the App Check debug token from Logcat
   (`DebugAppCheckProvider`) and register it in the Firebase console.
4. Without Firebase settings the app still runs: bundled kits, rule-based feedback, no AI.

Tests: `./gradlew check`.

## Prior work

Benchmate is built on **Knack**, the author's earlier open-source practice engine (Kotlin Multiplatform). During the
hackathon period we added: the hybrid coach, cloud authoring with review and on-device saving, the on-device polish
experiment, a new visual identity ("Campo") and new offline workshop kits (12 V solar battery, small solar home
system, bicycle inner tube).
