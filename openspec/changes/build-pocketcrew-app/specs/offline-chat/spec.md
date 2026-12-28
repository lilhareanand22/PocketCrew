# Spec Delta

## Purpose

Lets the user chat with an agent that runs fully on the phone and can use local information, with no network connection.

## ADDED Requirements

### Requirement: Chat works offline
The Offline Gemma screen SHALL answer without a network connection once the model is on the phone.

#### Scenario: Airplane mode
- **WHEN** the model is downloaded and the phone is in airplane mode
- **THEN** the user can send a message and get a reply

#### Scenario: Model missing
- **WHEN** the model is not downloaded
- **THEN** the screen offers the download instead of a message box that fails

### Requirement: The agent uses local tools
The agent SHALL be able to search the sample notes and read the battery level.

#### Scenario: Search notes
- **WHEN** the user asks about something in the notes
- **THEN** the agent searches the notes and answers from what it finds

#### Scenario: No matching note
- **WHEN** a search finds nothing
- **THEN** the agent is told that there are no matches

#### Scenario: Battery level
- **WHEN** the user asks about the battery
- **THEN** the agent answers with the phone's current battery level

### Requirement: Replies stream and can be stopped
On-device replies SHALL appear as they are generated, and the user SHALL be able to stop them.

#### Scenario: Streaming
- **WHEN** the agent is replying
- **THEN** the text grows on the screen before the reply is complete

#### Scenario: Stop
- **WHEN** the user taps Stop
- **THEN** generation ends, the text so far stays visible and the user can send another message
