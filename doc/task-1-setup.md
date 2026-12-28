# Task 1: Setup

This phase prepares the project and builds the Home screen. No agent runs yet.

## What was done

| Task | Result |
|---|---|
| 1.1 Build settings and libraries | `minSdk` 26, Java 21, all libraries added |
| 1.2 Optional Firebase file | The app builds with or without `google-services.json` |
| 1.3 Hilt and navigation | Home and five placeholder screens |
| 1.4 Home statuses | Cloud, Gemini Nano and Gemma |
| 1.5 README | Build steps and Firebase setup |
| 1.6 Build and tests | Both pass |

## Build settings

- **Versions** are in `gradle/libs.versions.toml`. ADK is 2.2.0, and its ML Kit module is 2.2.0-beta.
- **KSP** generates the Hilt code. Later phases also use it to turn `@Tool` functions into agent tools.
- **Hilt** 2.61 handles dependency injection.
- **JDK 21**: `gradle/gradle-daemon-jvm.properties` was changed from 25 to 21.
- **Packaging**: several libraries ship the same `META-INF` files, so they are merged.
- **Firebase file**: the google-services plugin is applied only if `app/google-services.json` exists.

## How the code is organised

All paths are under `app/src/main/java/com/example/pocketcrew/`.

| File | Job |
|---|---|
| `PocketCrewApplication.kt` | Starts Hilt |
| `di/AppModule.kt` | Tells Hilt how to create the shared objects |
| `MainActivity.kt` | Starts the Compose UI |
| `ui/PocketCrewNavHost.kt` | Moves between screens |
| `ui/Screen.kt` | Lists the screens |
| `ui/ScreenScaffold.kt` | Top bar with a Back button |
| `ui/PlaceholderScreen.kt` | Stands in for later screens |
| `home/HomeScreen.kt` | Shows the three statuses and the screen buttons |
| `home/HomeViewModel.kt` | Collects the statuses |
| `home/BackendStatus.kt` | The possible states |
| `home/StatusMessages.kt` | The text for each state |
| `data/NetworkMonitor.kt` | Tells whether the phone is online |
| `data/CloudConfig.kt` | Says whether Firebase is set up |
| `ondevice/NanoClient.kt` | What the app needs from Gemini Nano |
| `ondevice/MlKitNanoClient.kt` | The ML Kit version of it |
| `gemma/GemmaModelFile.kt` | Where the Gemma file will be saved |

## Dependency injection

- `@HiltAndroidApp` on the application and `@AndroidEntryPoint` on `MainActivity` turn Hilt on.
- `AppModule` creates one `CloudConfig`, `NetworkMonitor`, `NanoClient` and `GemmaModelFile` for the whole app.
- `HomeViewModel` is a `@HiltViewModel`. The screen gets it with `hiltViewModel()`.
- Tests do not start Hilt. They call the constructor with fakes.

## How Home gets its statuses

```text
CloudConfig -----(set up or not)-------+
NetworkMonitor --(online or not)-------+
NanoClient ------(checkStatus)---------+--> HomeViewModel --> HomeScreen
GemmaModelFile --(does the file exist)-+
```

- **Cloud**: "Not set up" if Firebase did not start. Otherwise it follows the network. "Ready" means configured and online. It does not prove that a request will succeed. That is tested in phase 2.
- **Nano**: read with ML Kit's `checkStatus()`. It is read again each time Home returns to the front, and every 5 seconds while Nano is downloading.
- **Gemma**: checks whether the model file exists. It will be saved in a folder that Android does not back up.

## Decisions

- **Nano never downloads by itself.** Home shows a "Download Nano" button only when Nano can be downloaded. The plan did not list this button as a task, but the `backend-status` spec requires it.
- **`NanoClient` and `NetworkMonitor` are interfaces** so that tests can use fakes.
- **Hilt** was chosen over a hand-written container.

## Tests

| File | Covers |
|---|---|
| `StatusMessagesTest.kt` | Every status message |
| `HomeViewModelTest.kt` | Network changes, Gemma refresh, Nano download, failure and polling |

## Checked on a Galaxy S24 FE

- Home showed: Cloud **Ready**, Nano **Not supported**, Gemma **Not downloaded**.
- All five screens opened and returned to Home.

## Not done or not checked yet

- **Gemma download**: Home shows the size, but the download button comes in phase 3.
- **Offline status on the phone**: tested only with unit tests. To check it, turn on airplane mode while Home is open.
- **Nano download button**: your phone does not support Nano, so it was tested only with a fake.
- **App Check**: added in phase 2.
