# Spec Delta

## Purpose

Shows several agents working on one request, either led by the cloud or running only on the phone, and makes clear what leaves the phone.

## ADDED Requirements

### Requirement: A cloud lead uses on-device helpers
In Crew Mode, a cloud lead SHALL be able to add tasks and call two on-device helpers: one that searches notes and one that writes text.

#### Scenario: Request needs several agents
- **WHEN** the user asks to find something in the notes, summarise it and add a task
- **THEN** the lead uses the helpers, adds the task and gives one final answer

#### Scenario: Helpers do not chat with the user
- **WHEN** a helper finishes its work
- **THEN** its result goes to the lead, and the lead replies to the user

### Requirement: Helpers run one at a time
The system SHALL run helpers one after another, even when the lead asks for several at once.

#### Scenario: Lead asks for both helpers
- **WHEN** the lead asks for both helpers in one step
- **THEN** the second helper starts only after the first has finished

### Requirement: The user is told what goes to the cloud
Before the first Crew Mode message, the system SHALL tell the user that their messages and the helpers' results are sent to the cloud.

#### Scenario: First use
- **WHEN** the user opens Crew Mode for the first time
- **THEN** the notice is shown, and no message can be sent until the user accepts it

#### Scenario: Later use
- **WHEN** the user has already accepted the notice
- **THEN** the screen still shows that this mode uses the cloud

### Requirement: Private mode stays on the phone
Private mode SHALL use only on-device agents. One lead SHALL add tasks and search notes, and SHALL call one writing helper.

#### Scenario: Offline
- **WHEN** the phone is offline, Gemma is ready and the user sends a request in Private mode
- **THEN** the request is answered on the phone

#### Scenario: Private mode fails
- **WHEN** an agent fails in Private mode and the cloud is available
- **THEN** the user sees an error and nothing is sent to the cloud

### Requirement: The two modes do not share conversations
Messages from Private mode SHALL NOT be included in Crew Mode requests.

#### Scenario: Switch from Private to Crew
- **WHEN** the user chats in Private mode, switches to Crew Mode and sends a message
- **THEN** the cloud request contains nothing from the private conversation

### Requirement: A helper failure is visible
The system SHALL show the user when a helper fails, even if the lead goes on to answer.

#### Scenario: Writer fails after output has started
- **WHEN** the writing helper's Nano model fails after producing some output
- **THEN** the app shows the failure and offers to run the whole request again with Gemma
