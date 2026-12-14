# Workout Tracker

A personal Android app for strength training plus running, built around one goal: making it easy to keep showing up.

## What it does

- **Today:** "Next up" follows an A → B → C rotation, so a missed day never breaks the plan. It also shows your weekly goal, a countdown to your goal test, quick logging for body weight and mock tests, and a **welcome-back easy session** (about 90% of your last weights) after a week or more off.
- **Workouts:** check off sets with one tap. Sets come pre-filled from last time. You also get:
  - a "Last: 135×8 · 135×8 · 135×7" line and a progressive-overload suggestion for every exercise
  - a rest timer that starts automatically
  - warm-up sets, duplicating or deleting sets, and drag-to-reorder exercises
  - notes, and a PR trophy when you beat a personal record
- **Running:** your Stage 1–4 walk/jog plan built in, with an interval timer that vibrates and beeps at every switch, even with the screen off. Log distance, time and effort; you see your pace. When your runs feel easy, the app suggests the next stage.
- **Calendar:** month view. Schedule routines, log past workouts, and move, duplicate or delete them.
- **Routines:** your A/B/C plan and the 5-day split templates are preloaded. Drag to reorder; duplicate, edit, schedule, or start.
- **Progress:** goal test tracker (push-ups, sit-ups, estimated 1.5-mile time), mock test history, workouts per week, body weight, and charts and PRs for each exercise (estimated 1RM, top weight, volume, best weight at each rep count).
- **Backup:** Settings → Export or Restore a JSON file. Everything is stored only on the phone, so export now and then.

## Install on your phone

1. Install the latest **Android Studio** (needs a version that supports AGP 8.10, from 2025 or newer).
2. **File → Open** this folder. Let Gradle sync finish.
3. On the phone, turn on **Developer options** (Settings → About phone → Software information → tap *Build number* 7 times). Then turn on **USB debugging**.
4. Plug the phone in, allow debugging, pick it in the device dropdown, and press **Run ▶**.

The app then stays installed. Re-run from Android Studio whenever you pull new changes. Your data stays.

## Tech

Kotlin · Jetpack Compose (Material 3) · Room · Navigation Compose · a foreground service for timers. Min Android 8.0, target Android 15.

`./gradlew testDebugUnitTest` runs the logic tests plus a Robolectric test that drives the main flows and saves screenshots to `app/build/screenshots/`.
