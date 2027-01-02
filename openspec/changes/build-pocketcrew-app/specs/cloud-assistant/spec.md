# Spec Delta

## Purpose

Lets the user manage a task list by chatting with a cloud agent, while keeping deletion under the user's control.

## ADDED Requirements

### Requirement: The assistant manages tasks
The Cloud Assistant SHALL be able to add, list and delete tasks when the user asks in chat.

#### Scenario: Add a task
- **WHEN** the user asks the assistant to add a task
- **THEN** the task is saved and the assistant confirms it

#### Scenario: List tasks
- **WHEN** the user asks which tasks they have
- **THEN** the assistant answers from the saved tasks

#### Scenario: Tasks survive a restart
- **WHEN** the user adds a task and restarts the app
- **THEN** the task is still in the list

### Requirement: Deleting a task needs approval
The system SHALL ask the user to approve each task deletion before it happens.

#### Scenario: User approves
- **WHEN** the assistant asks to delete a task and the user approves
- **THEN** the task is deleted and the assistant continues

#### Scenario: User declines
- **WHEN** the assistant asks to delete a task and the user declines
- **THEN** the task is kept and the assistant is told that the user declined

#### Scenario: Approval names the task
- **WHEN** the approval request is shown
- **THEN** it says which task will be deleted

### Requirement: Release builds contain no secret key
Release builds SHALL NOT contain an API key, any other secret credential or the OpenAI library. Debug builds MAY contain the developer's own OpenAI key, read from `local.properties`, which is never committed. Firebase requests SHALL be protected by app attestation.

#### Scenario: Attestation fails
- **WHEN** the cloud rejects a request because the app is not attested
- **THEN** the user sees a clear message that this build is not registered

#### Scenario: Release build
- **WHEN** a release build is produced
- **THEN** it does not contain the debug attestation provider, the OpenAI library or an OpenAI key

### Requirement: The user can choose the cloud provider
When a build has both Firebase and an OpenAI key, the Cloud Assistant SHALL let the user choose between them. Both SHALL use the same tasks, tools and delete approval.

#### Scenario: Switch provider
- **WHEN** the user switches to the other provider
- **THEN** a new chat starts on that provider and the saved tasks are kept

#### Scenario: No OpenAI key
- **WHEN** the build has no OpenAI key
- **THEN** no provider switch is shown and Firebase is used

#### Scenario: OpenAI rejects the key
- **WHEN** OpenAI rejects a request because the key is wrong
- **THEN** the user sees a message that says to check the key

### Requirement: Cloud failures are recoverable
The system SHALL show a clear message when a cloud request fails, and SHALL let the user try again.

#### Scenario: No network
- **WHEN** the user sends a message while offline
- **THEN** the app says that the cloud needs a connection and keeps the message so it can be sent again

#### Scenario: Quota is used up
- **WHEN** the cloud rejects a request because the quota is used up
- **THEN** the app says so and does not retry by itself
