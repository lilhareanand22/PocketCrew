# Design

## Context

See `proposal.md` for the motivation. These facts shape the approach. They come from the ADK `v2.2.0` source and the published libraries.

- The project is an empty Compose app: AGP 9.5.3, Kotlin Compose plugin 2.2.10, `minSdk` 24, Java 11, `compileSdk` 37.
- ADK needs `minSdk` 26 and `compileSdk` 37. Its LiteRT-LM module targets Java 21.
- `examples/demos/android-on-device` in the ADK repo is a standalone app that uses published libraries. It is the best setup template.
- The Galaxy S24 FE is not on Google's list of phones that support Gemini Nano.
- The Gemma file is 2,481,831,936 bytes. The server supports range requests.
- `LiteRtLmModel` runs one inference at a time and caches one conversation. It cannot be used again after `close()`.
- `LiteRtLmModel` ignores `maxOutputTokens`.
- ADK runs tool calls in parallel by default.
- ADK turns a failed single-turn sub-agent into an error text for its parent.

## Goals / Non-Goals

**Goals:**

- Use only APIs that exist in ADK 2.2.0.
- Keep routing and fallback in one small class that plain JVM tests can cover.
- Make it hard to send on-device work to the cloud by mistake.

**Non-Goals:**

- Multiple Gradle modules. Packages inside `app` are enough.
- Release hardening beyond a working App Check provider.

## Decisions

### 1. One module, Hilt, one ViewModel per screen

Packages: `home`, `cloud`, `gemma`, `ondevice`, `writer`, `memory`, `crew`, `trace`, `data` and `ui`. Hilt provides shared objects from `di/AppModule`. ViewModels expose a `StateFlow` and collect ADK events.

*Alternative:* A hand-written container. It needs less setup, but the project owner chose Hilt.

### 2. Firebase AI on the Gemini Developer API

```kotlin
Firebase.create(
  "gemini-4-hydrogen",
  FirebaseAI.getInstance(firebaseApp, GenerativeBackend.googleAI()),
)
```

This model works on the free Spark plan. ADK's samples and tests use `agentPlatform()` instead, which needs the paid Blaze plan. So the first cloud task is to prove that tool calls and approval work with `googleAI()`.

*Alternative:* Agent Platform. Switching later changes this one call.

### 3. App Check from the first cloud call

Firebase enforces App Check for Firebase AI. Debug builds use the debug provider and release builds use Play Integrity. The provider is picked through `debug` and `release` source sets, so the debug provider never ships.

The debug token is created by the app on the phone. The developer registers it in the Firebase console. It is never committed.

The google-services plugin is applied only when `google-services.json` exists. Without it the app still builds, and Home shows that the cloud is not set up.

### 4. Tool approval uses ADK's confirmation flow

`deleteTask` uses `@Tool(requireConfirmation = true)`. ADK then emits a call named `FunctionCall.REQUEST_CONFIRMATION_FUNCTION_CALL_NAME`. The app shows a dialog and answers with a `FunctionResponse` that has the same id and name, and `ToolConfirmation.CONFIRMED_KEY` set to true or false. `TaskSubAgentDemo.kt` shows this pattern.

### 5. `GemmaModel` wraps a replaceable engine

`GemmaModel` implements `Model` and is shared by every on-device agent. It opens the engine on first use and closes it after an idle period. Agents keep the wrapper, so they do not notice when the engine is replaced.

- **One at a time:** `LiteRtLmModel` already locks each inference. ADK releases that lock before a tool runs. So a Gemma lead can call a Gemma helper on the same model without a deadlock. The wrapper must not hold its own lock across a whole agent run, or it would bring that deadlock back.
- **Closing:** The wrapper counts active calls. It closes the engine only when the count is zero and the idle time has passed.
- **GPU then CPU:** ADK does not switch backends. The wrapper tries `Backend.GPU()` and, if initialisation throws, `Backend.CPU()`. A native crash cannot be caught, so a "GPU attempt in progress" flag is saved before the attempt and cleared after it. If the flag is still set at the next launch, the app uses the CPU.
- **Manifest:** GPU needs optional `uses-native-library` entries for `libOpenCL.so` and `libvndksupport.so`.
- **Threads:** Opening the engine blocks, so it runs off the main thread.
- **Streaming:** Every on-device run uses `StreamingMode.SSE`. The non-streaming call blocks and cannot be cancelled quickly.
- **Short replies:** These are requested in the instruction, because the token limit is ignored. A Stop button covers the rest.

### 6. Resumable download to a partial file

The download writes to a `.part` file and asks for the remaining bytes with a `Range` header. It sends `If-Range` with the saved ETag, so a changed file restarts instead of being joined wrongly. The file is renamed only when its size matches. Before starting, the app checks free space. The ADK sample deletes its partial file on failure, so it cannot be reused as is.

The download runs in a WorkManager foreground job, so leaving the screen does not stop it.

*Alternatives:* `DownloadManager` gives less control over resume and errors. A coroutine tied to a screen stops when the user leaves.

### 7. `FallbackModel` decides before and during a call

`FallbackModel` implements `Model`. It takes a Nano model, a Gemma model, a way to read Nano's status and a listener for routing events.

```text
request --> Nano ready? --no--> Gemma
                |
               yes
                v
              Nano --ok--> done
                |
                +-- cancelled -----------> stop
                +-- failed, no output ---> Gemma, once
                +-- failed mid-output ---> error, offer "Retry with Gemma"
```

- **Output** means non-empty text or a function call. Nano can send empty chunks first, and those do not count.
- **Failure** means a thrown exception or a response with an error code or message. An empty finish also counts as a failure.
- **Cancellation** is always rethrown.
- Errors are caught only from the Nano flow, not from the code that collects it. Otherwise a UI error would look like a model failure.
- **Status** is read with ML Kit's `checkStatus()`. ADK's `initGenerativeModel()` is not used for this, because it starts a download by itself.
- **Retry with Gemma** repeats the request with Nano skipped for that one run.
- **No cloud:** Both model parameters use an `OnDeviceModel` interface that extends `Model`. Only the Nano, Gemma and simulated models implement it. The Firebase model does not, so passing it does not compile.

### 8. Simulated Nano is a debug-only fake

It has three behaviours: works, fails before output and fails after output. It implements `OnDeviceModel` and lives in the `debug` source set. The badge reads "Simulated Nano", so it is never mistaken for the real model.

### 9. Crew Mode and Private mode

```text
CREW MODE                              PRIVATE MODE
crew_lead    Firebase + addTask        private_lead   Gemma + addTask,
  |                                      |                   searchNotes
  +-- gemma_notes   Gemma                |
  |                 + searchNotes        +-- local_writer  FallbackModel
  +-- local_writer  FallbackModel
```

- Both use `InMemoryRunner(App(appName = "pocket_crew", rootNode = lead))`. ADK rejects sub-agent modes when the root is not passed as `rootNode`.
- Sub-agents use `AgentMode.SINGLE_TURN`. The run uses `ToolExecutionMode.SEQUENTIAL`, so helpers never run in parallel.
- `maxLlmCalls` is set to a small number, because a small model can loop on a tool.
- Each mode has its own runner and session. Private messages can therefore never appear in a cloud request.
- The lead sees each helper's final answer, not its tool calls. The final answer can still quote a note, so the user is told before the first message.
- `private_lead` has both tools itself. This needs fewer model runs than copying the crew, and each agent switch makes Gemma read its prompt again.

If `local_writer` fails after output has started, ADK gives the lead an error text. The app finds the failure through the routing listener, shows it, and offers a retry of the whole request with Nano skipped.

### 10. Memory Chat runs on Gemma with Room

It uses `RoomSessionService.fromContext()` with a fixed session id. The screen reloads its messages from the saved events. Gemma keeps the history on the phone.

### 11. The trace is built from ADK events

One mapper turns events into trace rows: agent, tool call, tool result and error. Routing events from `FallbackModel` and `GemmaModel` add the backend and any fallback. The trace is kept in memory for the current screen only.

### 12. Simple local data

Tasks are saved in `SharedPreferences` and shared by Cloud Assistant, Crew Mode and Private mode. Notes are a small read-only list in the app. Neither needs a database.

### 13. OpenAI as a second cloud provider, in debug builds only

Cloud Assistant uses ADK's `ChatCompletions` model with the same agent and tools. Firebase stays the default. Each provider has its own runner, so switching starts a new chat.

The key comes from `OPENAI_API_KEY` in `local.properties`. Gradle puts it in `BuildConfig` for debug builds only. The OpenAI library is a `debugImplementation`, and `debug` and `release` source sets have the same function names, so release builds contain neither. A debug APK does contain the key and must not be shared. App Check does not protect OpenAI requests.

The model is `gpt-5.4-mini`. ADK 2.2.0 cannot set `reasoning_effort`, and newer OpenAI models call tools through Chat Completions only when it is `none`. That is this model's default. A model can be changed only if it allows tool calls without setting it.

*Alternative:* A server that holds the key. It is safe for release builds, but it must be built, hosted and protected. ADK's Responses API is not in 2.2.0.

## Risks / Trade-offs

- [ADK does not test `googleAI()`] → Prove tool calls and approval first. If they fail, stop and ask before moving to the paid plan.
- [Gemma may not fit in memory on an 8 GB phone] → Check available memory before loading, close when idle, and test on the S24 FE early in the Gemma phase.
- [The GPU may fail or crash on this phone's chip] → Fall back to CPU and remember a crash.
- [Gemma may choose tools badly] → Use few tools, short instructions and a low call limit.
- [Real Nano cannot be tested on the target phone] → Use unit tests and Simulate Nano. State clearly that real Nano is untested.
- [Library versions may clash] → The setup phase ends with a full build before any feature work.
- [ADK ML Kit is a beta] → Only the Nano model class touches it.
- [Release shrinking may remove code ADK needs] → Build and open the release variant in the polish phase.

## Migration Plan

There are no users or saved data to migrate. Each phase is a separate stopping point, so a problem can be undone by going back to the last tested phase.

## Open Questions

- How long should Gemma stay loaded when idle? Start with two minutes and adjust it after testing on the phone.
- How much free memory should loading need? Measure it on the S24 FE in the Gemma phase.
