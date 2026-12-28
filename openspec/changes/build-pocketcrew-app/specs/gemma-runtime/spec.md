# Spec Delta

## Purpose

Gets the Gemma model onto the phone and runs it safely within the phone's memory limits, for every on-device feature.

## ADDED Requirements

### Requirement: Gemma download shows progress
The system SHALL download Gemma only when the user asks, and SHALL show progress until it ends.

#### Scenario: Download starts
- **WHEN** the user starts the download
- **THEN** the app shows how much has been downloaded and the total size

#### Scenario: User leaves the screen
- **WHEN** the user leaves the screen during a download
- **THEN** the download continues and its progress is still visible

#### Scenario: Metered connection
- **WHEN** the user starts the download on a metered connection
- **THEN** the app warns about the size and asks before it starts

### Requirement: Gemma download can resume
The system SHALL continue an interrupted download from where it stopped.

#### Scenario: Connection is lost
- **WHEN** the connection is lost during a download and later returns
- **THEN** the download continues without fetching the saved part again

#### Scenario: File changed on the server
- **WHEN** the server's file has changed since the download began
- **THEN** the download starts again from the beginning

### Requirement: Only a complete model is used
The system SHALL NOT load a model file until the full file has been downloaded.

#### Scenario: Partial file
- **WHEN** only part of the model has been downloaded
- **THEN** Gemma is shown as not ready

#### Scenario: Not enough storage
- **WHEN** the phone does not have enough free storage for the rest of the file
- **THEN** the download does not start and the app says how much space is needed

### Requirement: One shared Gemma model
All on-device features SHALL share one loaded Gemma model, and it SHALL run one inference at a time.

#### Scenario: Two requests
- **WHEN** a second request arrives while Gemma is answering another
- **THEN** the second request waits and no second copy of the model is loaded

### Requirement: Gemma tries the GPU, then the CPU
The system SHALL try to run Gemma on the GPU first, and SHALL use the CPU if the GPU does not work.

#### Scenario: GPU fails to start
- **WHEN** Gemma cannot start on the GPU
- **THEN** it starts on the CPU and the app shows that the CPU is in use

#### Scenario: GPU crashed the app
- **WHEN** the app crashed during its last attempt to start on the GPU
- **THEN** the next attempt uses the CPU

### Requirement: Gemma is released when idle
The system SHALL release Gemma's memory after a period without use, and SHALL load it again when needed.

#### Scenario: Idle, then used again
- **WHEN** Gemma was released while idle and the user sends a new message
- **THEN** Gemma loads again and answers

#### Scenario: Busy
- **WHEN** Gemma is generating a reply
- **THEN** it is not released

### Requirement: Unsuitable phones are handled
The system SHALL explain when Gemma cannot run because of low memory or an unsupported phone.

#### Scenario: Low memory
- **WHEN** there is not enough free memory to load Gemma
- **THEN** the app does not load it and suggests closing other apps

#### Scenario: Unsupported phone
- **WHEN** the phone cannot run Gemma on either the GPU or the CPU
- **THEN** the app says that Gemma is not supported and the cloud features still work
