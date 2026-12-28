# PocketCrew

An Android demo of Google's ADK for Kotlin with cloud and on-device agents.

The app is built in phases. Phase 1 (setup and Home) and phase 2 (Cloud Assistant) are built. See `doc/` for what each phase added, and `openspec/changes/build-pocketcrew-app/` for the plan.

## Requirements

- Android SDK with API 37
- JDK 21 or newer to start Gradle. Gradle runs the build itself on JDK 21.
- A phone or emulator with Android 8.0 (API 26) or newer

## Build

Build the app:

```bash
./gradlew assembleDebug
```

Run the unit tests:

```bash
./gradlew testDebugUnitTest
```

Install on a connected phone:

```bash
./gradlew installDebug
```

## Firebase setup

The cloud features need your own Firebase project. The app builds and runs without it, and Home then says the cloud is not set up.

1. In the [Firebase console](https://console.firebase.google.com/), create a project on the free Spark plan.
2. Add an Android app with the package name `com.example.pocketcrew`.
3. Set up **AI Logic** and choose the **Gemini Developer API**.
4. Download `google-services.json` and put it in `app/`. Git ignores this file.
5. Build again.

### App Check debug token

Firebase AI rejects requests from apps that App Check does not know. Debug builds use the App Check debug provider. Release builds use Play Integrity.

1. Run a debug build and open the app.
2. Search Logcat for `DebugAppCheckProvider` and copy the token.
3. In the Firebase console, open **Security > App Check > Apps**, choose **Manage debug tokens** for this app and add the token.

Keep the token private. Do not commit it. Reinstalling the app creates a new one.
