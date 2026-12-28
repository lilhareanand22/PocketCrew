# Spec Delta

## Purpose

Shows an on-device agent that remembers a conversation after the app is closed, with the history stored only on the phone.

## ADDED Requirements

### Requirement: Chat history survives a restart
Memory Chat SHALL save the conversation on the phone and show it again after a restart.

#### Scenario: Reopen the app
- **WHEN** the user chats, closes the app fully and opens Memory Chat again
- **THEN** the earlier messages are shown in order

#### Scenario: Agent remembers
- **WHEN** the user tells the agent a fact, restarts the app and asks about it
- **THEN** the agent has the earlier messages available when it answers

### Requirement: History stays on the phone
Memory Chat SHALL use only on-device models, and SHALL NOT send its history to the cloud.

#### Scenario: Offline
- **WHEN** the phone is offline and the model is ready
- **THEN** Memory Chat still works with its full history

### Requirement: History can be cleared
The user SHALL be able to delete the saved conversation.

#### Scenario: Clear history
- **WHEN** the user clears the history and confirms
- **THEN** the messages are deleted and the agent no longer has them
