# Task 2: Cloud Assistant

This phase adds the first agent. You chat with a cloud model (Gemini) and it manages a task list. It must ask you before it deletes a task.

## What was done

| Task | Result |
|---|---|
| 2.1 App Check | Debug provider in debug builds, Play Integrity in release builds |
| 2.2 First cloud reply | Got a reply on the phone |
| 2.3 Task store and tools | `addTask`, `listTasks` and `deleteTask` |
| 2.4 Tools on the free tier | Tool calls and delete approval work with `GenerativeBackend.googleAI()` |
| 2.5 Chat screen and approval | Shared chat screen, `CloudViewModel` and approval dialog |
| 2.6 Agent Trace | Every step of a run, in a bottom panel |
| 2.7 Error messages | Built and unit tested. **The airplane mode check is still open.** |
| 2.8 Build and tests | Both pass |

## The parts

```text
ChatScreen <-- state --- CloudViewModel ---> ADK runner ---> task_assistant agent
     |                        |                                  |          |
     +--- send, approve ----->+                             Gemini model   TaskTools
                              |                            (Firebase AI)      |
                              +--- event --> trace rows                    TaskStore
```

All paths are under `app/src/main/java/com/example/pocketcrew/`.

| File | Job |
|---|---|
| `cloud/CloudModel.kt` | Creates the Gemini model |
| `cloud/CloudAgent.kt` | The agent: its name, instruction and tools |
| `cloud/CloudViewModel.kt` | Runs the agent and holds the screen state |
| `cloud/CloudErrors.kt` | Turns failures into messages |
| `data/TaskStore.kt` | Saves the tasks |
| `data/TaskTools.kt` | The three tools the agent can call |
| `ui/chat/ChatScreen.kt` | Messages, text box and Trace button |
| `ui/chat/ChatUiState.kt` | What the chat screen shows |
| `ui/chat/ApprovalDialog.kt` | Approve or Decline |
| `trace/TraceRow.kt` | One step of a run |
| `trace/TraceMapper.kt` | Turns an ADK event into trace rows |
| `trace/TracePanel.kt` | Shows the rows |
| `di/AppModule.kt` | Tells Hilt how to create the model and the store |

The chat screen and the trace do not depend on the cloud. Later phases can reuse them.

## ADK words used here

- **Model**: the thing that writes answers. Here it is Gemini.
- **Agent** (`LlmAgent`): a model with a name, an instruction and tools.
- **Tool**: a Kotlin function that the model can ask the app to run.
- **Runner**: runs the agent and keeps the conversation (the session).
- **Event**: one thing that happened, such as a reply, a tool call or a tool result.

## What happens when you send a message

1. `ChatScreen` calls `send()` on the ViewModel.
2. The ViewModel checks that the phone is online.
3. It gives the message to `runner.runAsync(...)`. This returns a stream of events.
4. The model may ask for a tool, for example `addTask`. ADK runs the function and sends the result back to the model.
5. The model writes a reply.
6. For each event, the ViewModel adds trace rows and, if there is text, a chat message.

## Tools

A tool is a normal function with `@Tool`:

```kotlin
@Tool(description = "Adds a task to the user's task list.")
fun addTask(@Param("What needs doing") title: String): Map<String, Any>
```

At build time, KSP generates `TaskTools_GeneratedTools.kt`. It adds `generatedTools()`, which the agent receives. The model reads the descriptions to decide which tool to call.

A tool returns a map. A problem is returned as `"error"`, so the model can explain it.

## Delete approval

`deleteTask` has `requireConfirmation = true`. ADK then does not run it straight away.

```text
model asks deleteTask(id = 1)
   -> ADK sends the call "adk_request_confirmation" and stops
   -> app shows: Delete the task "Buy milk"?
   -> user taps Approve or Decline
   -> app sends back the same call id with confirmed = true or false
   -> ADK runs the tool, or tells the model it was rejected
   -> model writes the reply
```

- The dialog looks up the id, so it can **name the task**.
- Closing the dialog counts as **Decline**.
- If the model asks to delete several tasks, you answer one dialog at a time. The answers are then sent together.

## Task storage

Tasks are saved in `SharedPreferences`, as text:

```text
3             <- the next free id
1	Buy milk    <- id, tab, title
2	Call Sam
```

An id is never used twice. So an old id cannot delete a newer task.

`TaskStore` only needs a `load` and a `save` function. Tests use a variable in place of `SharedPreferences`.

## Agent Trace

Tap **Trace** to see the steps: agent replies, tool calls with their input, tool results and errors. Each row shows the agent and where it ran.

The trace is kept in memory only. It is gone when you leave the screen.

## Error messages

| Problem | Message |
|---|---|
| No network | The cloud needs a connection |
| Free quota used up | Wait a while, then try again |
| App Check rejects the app | This build is not registered |
| AI Logic not set up | AI Logic is not set up in the Firebase project |
| The model sends no text | The assistant sent an empty reply |
| Anything else | "The request failed:" and the reason |

Every failure has a **Try again** button. The app never retries by itself.

If a tool already ran before the failure, Try again does not resend your message. It asks the model to continue. This avoids adding the same task twice.

## App Check

App Check proves to Firebase that requests come from your app. No API key is stored in the app.

- `src/debug/.../AppCheckProvider.kt` uses a debug token. You register it in the Firebase console.
- `src/release/.../AppCheckProvider.kt` uses Play Integrity.

The two files have the same function name, so each build type gets its own version. The release build does not contain the debug provider.

## Tests

| File | Covers |
|---|---|
| `data/TaskStoreTest.kt` | Saving, deleting, ids and unusual titles |
| `data/TaskToolsTest.kt` | The three tools |
| `cloud/CloudViewModelTest.kt` | Add, approve, decline, offline, retry and empty reply |
| `cloud/CloudErrorsTest.kt` | Every error message |
| `trace/TraceMapperTest.kt` | Agent, tool call, tool result and error rows |

`CloudViewModelTest` uses a **fake model** that gives prepared answers. So the tests need no network and no quota.

## Checked on a Galaxy S24 FE

- A plain message got a reply.
- Add and list worked. A task was still there after the app was reinstalled.
- Decline kept the task. Approve deleted it.
- The trace showed the tool calls and results.
- No App Check error was logged.

## Seen while testing

- **Slow replies**: one reply took more than a minute. The screen shows "Working…" until it arrives.
- **Empty reply**: once, after a decline, the model sent nothing. It worked when tried again. The app now shows a message for this.
- **Logcat warning** "response schema is not supported in Firebase": Firebase drops one optional part of each tool description. The tools still work.

## Not done or not checked yet

- **Airplane mode**: turn it on, send a message and check that you see the connection message. Then turn it off and tap Try again. After that, mark task 2.7 as done.
- **Quota and attestation messages**: tested only with unit tests.
- **App Check enforcement**: check in the Firebase console that it is turned on for AI Logic. The app cannot show this.
- **Release build with Play Integrity**: not tested.
- **Chat history**: it is lost when you leave the screen. Saved history comes with Memory Chat.
