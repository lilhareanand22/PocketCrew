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

## Architecture

```mermaid
flowchart TB
    User(["User"])

    subgraph Phone["On the phone"]
        UI["UI: Jetpack Compose<br/>ChatScreen, ApprovalDialog, TracePanel"]
        VM["CloudViewModel<br/>screen state and trace rows"]

        subgraph ADK["Agent layer: ADK for Kotlin"]
            Runner["InMemoryRunner<br/>keeps the session"]
            Agent["LlmAgent: task_assistant<br/>instruction and tools"]
            Tools["TaskTools<br/>add, list, delete"]
        end

        Store[("TaskStore<br/>SharedPreferences")]
    end

    subgraph Google["In the cloud: Google"]
        Firebase["Firebase AI Logic<br/>checks App Check"]
        Gemini["Gemini model"]
    end

    User <--> UI
    UI <-- "actions and state" --> VM
    VM <-- "message and events" --> Runner
    Runner <--> Agent
    Agent <-- "tool calls" --> Tools
    Tools <--> Store
    Agent <-- "prompts and replies" --> Firebase
    Firebase <--> Gemini
```

## The files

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

## AI technologies we learned

| Technology | What it is | How we used it |
|---|---|---|
| **Generative AI / LLM** | A large language model that writes text | It understands your message and writes the reply |
| **Gemini** | Google's LLM family | We use `gemini-4-hydrogen` |
| **Firebase AI Logic** | Lets an app call Gemini without its own server | `cloud/CloudModel.kt` |
| **Gemini Developer API** | The Gemini service with a free tier | `GenerativeBackend.googleAI()` |
| **ADK (Agent Development Kit) for Kotlin** | Google's library for building agents | Agent, runner, tools and events |
| **KSP** | Generates Kotlin code at build time. Not AI itself | Turns `@Tool` functions into agent tools |
| **Firebase App Check** | Security, not AI | Stops other apps from using our AI quota |

## AI keywords

| Keyword | Simple meaning | In our app |
|---|---|---|
| **Prompt** | The text sent to the model | Your message, plus the conversation so far |
| **System instruction** | Rules the model follows in every reply | `instruction` in `CloudAgent.kt` |
| **Token** | A small piece of text that the model counts | One request used about 300 to 750 tokens in our test |
| **Thinking tokens** | Tokens the model uses to reason before it answers | Seen in the usage numbers while testing |
| **Context** | Everything the model can see for one request | It grows with each message, so requests get bigger |
| **Quota** | How much you may use for free | We show a message when it is used up |
| **Latency** | How long the model takes to answer | Sometimes more than a minute |
| **Agent** | A model with instructions and tools, that can act | `task_assistant` |
| **Tool calling (function calling)** | The model asks the app to run a function | `addTask`, `listTasks`, `deleteTask` |
| **Tool schema** | The name, description and inputs of a tool | Made by KSP from `@Tool` and `@Param` |
| **Human-in-the-loop** | A person approves before the AI acts | The delete approval dialog |
| **Runner** | Runs the agent step by step | `InMemoryRunner` |
| **Session** | The conversation the runner remembers | In memory, lost when you leave the screen |
| **Event** | One thing that happened in a run | Reply, tool call, tool result or error |
| **Trace (observability)** | A record of what the agent did | The Agent Trace panel |
| **Fake model** | A stand-in model with prepared answers | Used in unit tests |

Later phases add **on-device AI** (Gemma and Gemini Nano), **model fallback** and **multi-agent** runs.

## Flow: sending a message

Here you ask the assistant to add a task.

```mermaid
sequenceDiagram
    actor User
    participant Chat as ChatScreen
    participant VM as CloudViewModel
    participant ADK as ADK runner and agent
    participant AI as Gemini
    participant Tool as TaskTools

    User->>Chat: "Add a task: buy milk"
    Chat->>VM: send(text)
    VM->>VM: Is the phone online?
    VM->>ADK: runAsync(message)
    ADK->>AI: message + instruction + tool list
    AI-->>ADK: call addTask(title)
    ADK->>Tool: run addTask
    Tool-->>ADK: id and title
    ADK->>AI: tool result
    AI-->>ADK: "I added it."
    ADK-->>VM: events
    VM-->>Chat: new message and trace rows
```

The model never runs code itself. It only **asks** for a tool. ADK runs it on the phone.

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

```mermaid
flowchart TD
    A["Model asks for deleteTask(id)"] --> B["ADK pauses the tool and asks for confirmation"]
    B --> C{"Dialog: Delete this task?"}
    C -- "Approve" --> D["ADK runs deleteTask"]
    C -- "Decline or close" --> E["ADK tells the model it was rejected"]
    D --> F["Model writes the reply"]
    E --> F
```

The app answers with the same call id and `confirmed = true` or `false`.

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

```mermaid
flowchart TD
    S["Send"] --> O{"Online?"}
    O -- "No" --> M["Show a message and Try again"]
    O -- "Yes" --> R["Run the agent"]
    R --> X{"Result"}
    X -- "Reply or approval request" --> OK["Show it"]
    X -- "Error or empty reply" --> M
    M -- "Try again" --> T{"Did a tool already run?"}
    T -- "No" --> Same["Send the same request"]
    T -- "Yes" --> Cont["Ask the model to continue"]
    Same --> O
    Cont --> O
```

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
