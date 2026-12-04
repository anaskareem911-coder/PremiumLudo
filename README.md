# Premium Ludo

A native Android Ludo game built with Kotlin and Jetpack Compose. Play locally with 2–4 people, pass the device between turns, or play against AI opponents.

## Features

- Interactive four-color board with four tokens per player.
- Configurable 2–4 player Pass & Play and single-player-vs-bots modes.
- Dice rolling, legal move selection, exact-roll finishing, captures, and safe squares.
- Sixes grant another roll; three consecutive sixes pass the turn.
- A strategic bot prioritizes winning moves and captures, and avoids threatened cells.
- Automatic win detection and a new-game action.
- GitHub Actions runs unit tests and builds release APK and AAB artifacts.

## Build and run

Open the project in Android Studio and allow Gradle sync. It uses Android Gradle Plugin 8.7.3 and Gradle 8.9, with JDK 17 and Android SDK 35.

```shell
gradle :app:testDebugUnitTest
gradle :app:assembleRelease :app:bundleRelease
```

The workflow uploads the generated release APK and AAB on pushes to `main`, pull requests, and manual runs. These are unsigned release artifacts; configure Android signing before distributing an installable release to users.

The app's package and application ID are `com.premium.ludo`. It targets Android 15 (API 35), with minimum Android 7.0 (API 24).
