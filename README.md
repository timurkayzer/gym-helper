# Gym Helper

Android app for interval (timed circuit) training and weight training with per-day exercise lists.

## Features

- **Interval training** — programs with multiple exercise days, configurable round/rest timers, gong between phases, pause and stop.
- **Weight training** — programs with exercise days, sets and reps per exercise, log weight per set, sessions saved to Room; last session weight is suggested next time.
- **Copy day** — clipboard button on each exercise day (weight: name + sets × reps; interval: day settings + exercise names).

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

JVM unit tests live in `app/src/test`. They cover interval phase building and timer state, weight session set logging and progress, copy/import of day lists, and timer colors.

GitHub Actions (`.github/workflows/ci.yml`) runs the unit tests and builds the debug APK on every push to `main` and every pull request; the APK and test reports are uploaded as build artifacts.

## Stack

- Kotlin, Jetpack Compose, Material 3
- Room (local database)
- Navigation Compose
