# Tasks

Work on one phase at a time. Each phase ends with a build, fixes and a stop. Do not start the next phase until the user has tested and said to go on.

## 1. Setup

- [x] 1.1 Set `minSdk` 26 and Java 21, and add KSP and the ADK, Firebase, LiteRT-LM and ML Kit dependencies to the version catalog. Verify that `./gradlew assembleDebug` succeeds.
- [x] 1.2 Apply the google-services plugin only when `app/google-services.json` exists. Verify that the app builds without the file.
- [x] 1.3 Add `PocketCrewApplication`, Hilt dependency injection and navigation with a placeholder for each screen. Verify that every screen opens from Home.
- [x] 1.4 Build the Home screen with cloud, Nano and Gemma statuses, using ML Kit's `checkStatus()` for Nano. Verify with unit tests for each status message.
- [x] 1.5 Write the README with the build steps and the Firebase setup, including the App Check debug token. Verify that each command runs as written.
- [x] 1.6 Run `./gradlew assembleDebug testDebugUnitTest`, fix any errors, then stop for the user to test Home on the phone.

## 2. Cloud Assistant

Needs from the user first: a Firebase project on the Spark plan, AI Logic set up with the Gemini Developer API, and `google-services.json` in `app/`.

- [x] 2.1 Add App Check with the debug provider in the `debug` source set and Play Integrity in `release`. Verify that `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` does not list the debug provider.
- [x] 2.2 Ask the user to register the debug token printed in Logcat. Verify that a plain cloud message gets a reply.
- [x] 2.3 Add the saved task store and the `addTask`, `listTasks` and `deleteTask` tools, with `requireConfirmation = true` on `deleteTask`. Verify with unit tests for the store and the tools.
- [x] 2.4 Prove that a tool call and a delete approval work with `GenerativeBackend.googleAI()`. Verify on the phone. If this fails, stop and tell the user before trying another provider.
- [x] 2.5 Build the shared chat screen, the `CloudViewModel` and the approval dialog that names the task. Verify approve and decline with unit tests that use a fake `Model`.
- [x] 2.6 Add the event-to-trace mapper and the trace panel. Verify with unit tests for agent, tool call, tool result and error rows.
- [x] 2.7 Handle offline, quota and attestation errors with clear messages. Verify with unit tests for each message and an airplane mode check.
- [x] 2.8 Run `./gradlew assembleDebug testDebugUnitTest`, fix any errors, then stop for the user to test Cloud Assistant.
- [x] 2.9 Add OpenAI as a second provider in debug builds, with a switch that starts a new chat and messages for OpenAI errors. Verify with unit tests, and check that the release variant has no OpenAI library and no key.
- [x] 2.10 Stop for the user to test OpenAI on the phone. Verify a real reply, an added task and an approved delete.

## 3. Gemma

- [ ] 3.1 Add the resumable download with `Range`, `If-Range`, a storage check and a size check. Verify with unit tests against a local test server for resume, changed file and wrong size.
- [ ] 3.2 Run the download as a WorkManager foreground job with progress, cancel and a metered connection warning. Verify on the phone that it continues after leaving the screen and resumes after airplane mode.
- [ ] 3.3 Add the `OnDeviceModel` interface and `GemmaModel` with lazy loading, an active call count and idle close. Verify with unit tests that use a fake engine for sharing, idle close, reload and no close while busy.
- [ ] 3.4 Add GPU then CPU loading, the saved GPU attempt flag and the native library manifest entries. Verify with unit tests for a failed GPU start and for a leftover flag.
- [ ] 3.5 Add the memory check and the messages for low memory and unsupported phones. Measure memory use on the S24 FE and record the limit in `design.md`.
- [ ] 3.6 Add the sample notes and the `searchNotes` and `getBatteryLevel` tools. Verify with unit tests for match, no match and battery level.
- [ ] 3.7 Build the Offline Gemma screen with streaming, Stop and the trace panel. Verify in airplane mode on the phone, including sending a message after Stop.
- [ ] 3.8 Run `./gradlew assembleDebug testDebugUnitTest`, fix any errors, then stop for the user to test the download and chat.

## 4. Fallback and Local Writer

- [ ] 4.1 Add `FallbackModel` with fake models in tests. Verify with unit tests that:
  - Nano handles the request when it is ready
  - Gemma handles it when Nano is not ready, or its status cannot be read
  - Gemma is called once when Nano throws before output
  - Gemma is called once when Nano returns an error response before output
  - empty chunks followed by a failure count as no output
  - a failure after output is shown and Gemma is not called
  - cancelling before or after output never calls Gemma
  - an error in the collecting code never calls Gemma
  - a Gemma failure during the retry ends the request
  - "Retry with Gemma" does not call Nano
- [ ] 4.2 Add the Nano model behind `OnDeviceModel`, without starting a download by itself. Verify that Home shows "not supported" on the S24 FE and that requests go to Gemma.
- [ ] 4.3 Add the simulated Nano and its three settings in the `debug` source set. Verify that the release variant compiles without it.
- [ ] 4.4 Build the Local Writer with Summarise, Rewrite, a text limit, the model badge, the "Retry with Gemma" button and the trace panel. Verify each simulated setting on the phone.
- [ ] 4.5 Run `./gradlew assembleDebug testDebugUnitTest`, fix any errors, then stop for the user to test fallback and the Local Writer.

## 5. Memory Chat

- [ ] 5.1 Add the Memory Chat agent on Gemma with `RoomSessionService`, and reload saved messages when the screen opens. Verify that messages remain after a force stop.
- [ ] 5.2 Add Clear history with a confirmation. Verify that the agent no longer knows an earlier fact.
- [ ] 5.3 Add the model badge and the trace panel. Verify that both match what ran.
- [ ] 5.4 Run `./gradlew assembleDebug testDebugUnitTest`, fix any errors, then stop for the user to test Memory Chat.

## 6. Crew Mode

- [ ] 6.1 Add `crew_lead`, `gemma_notes` and `local_writer` with `AgentMode.SINGLE_TURN`, `App(rootNode = ...)`, `ToolExecutionMode.SEQUENTIAL` and a low call limit. Verify with fake models that helpers never overlap and that the lead receives only their final answers.
- [ ] 6.2 Add `private_lead` with `addTask` and `searchNotes`, and `local_writer` as its only helper. Verify with a unit test that no cloud model is used when an on-device model fails.
- [ ] 6.3 Give each mode its own runner and session. Verify with a unit test that a cloud request contains nothing from the private conversation.
- [ ] 6.4 Build the Crew screen with the mode switch, the cloud notice, the badge and the trace panel. Verify that no message can be sent before the notice is accepted.
- [ ] 6.5 Show helper failures and offer to run the whole request again with Gemma. Verify with the simulated "fail after output" setting.
- [ ] 6.6 Run `./gradlew assembleDebug testDebugUnitTest`, fix any errors, then stop for the user to test both modes, with Private mode in airplane mode.

## 7. Polish

- [ ] 7.1 Check every screen for offline, low memory, failed download and unsupported phone. Verify that each shows a clear message and a way forward.
- [ ] 7.2 Check dark theme, large text and TalkBack labels on every screen. Verify that nothing is cut off or unlabelled.
- [ ] 7.3 Build the release variant and add any keep rules it needs. Verify that it opens and that each on-device screen works.
- [ ] 7.4 Search the app and the repository for secrets. Verify that there is no Gemini key, OpenAI key, debug token or `google-services.json` in Git, and no OpenAI key in the release APK.
- [ ] 7.5 Update the README with what was tested, and state that real Gemini Nano is untested. Verify it against the final app.
- [ ] 7.6 Run `./gradlew assembleDebug testDebugUnitTest`, fix any errors, then stop for the user's final test.
