# Gym Helper

Android app for interval (timed circuit) training and weight training with per-day exercise lists.

## Features

- **Interval training** — programs with multiple exercise days, configurable round/rest timers, gong between phases, pause and stop.
- **Weight training** — programs with exercise days, sets and reps per exercise, log weight per set, sessions saved to Room; last session weight is suggested next time.
- **Copy day** — clipboard button on each exercise day (weight: name + sets × reps; interval: day settings + exercise names).
- **History** — every finished workout is saved and listed from the main screen (All / Interval / Weight). Weight details show a table of all sets with the top weight compared with last time; interval details show the time and pauses for each exercise and rest. A workout's summary opens automatically when it ends.

## Build

```bash
cd gym-helper
./gradlew assembleDebug
```

Open the `gym-helper` folder in Android Studio or install the APK from `app/build/outputs/apk/debug/`.

Gradle 8.7 needs JDK 17 (newer JDKs are not supported); set `JAVA_HOME` to a JDK 17 if your default is newer.

## Tests

```bash
./gradlew testDebugUnitTest
```

JVM unit tests live in `app/src/test`. They cover interval phase building, timer state and what is recorded for history, weight session set logging and progress, history details and comparisons, copy/import of day lists, and formatting. Database tests run on Robolectric: they save and read history, and upgrade a real version 3 database built from the committed schema in `app/schemas` to check that no data is lost.

When changing a Room entity, bump the database version, add a migration to `AppDatabase.ALL_MIGRATIONS`, and commit the newly exported schema JSON.

GitHub Actions (`.github/workflows/ci.yml`) runs the unit tests and builds the debug APK on every push to `main` and every pull request; the APK and test reports are uploaded as build artifacts.

## Stack

- Kotlin, Jetpack Compose, Material 3
- Room (local database)
- Navigation Compose
