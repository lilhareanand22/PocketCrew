# Spec Delta

## Purpose

Defines which on-device model handles a request, and when a failure moves from Gemini Nano to Gemma, so that work never leaves the phone unexpectedly.

## ADDED Requirements

### Requirement: Nano is used only when ready
The system SHALL check Nano's status for each request, and SHALL use Gemma when Nano is not ready.

#### Scenario: Nano is ready
- **WHEN** a request starts and Nano is ready
- **THEN** Nano handles the request

#### Scenario: Nano is not ready
- **WHEN** a request starts and Nano is unsupported, not downloaded or still downloading
- **THEN** Gemma handles the request and Nano is not called

#### Scenario: Status check fails
- **WHEN** Nano's status cannot be read
- **THEN** Gemma handles the request

### Requirement: Early failure retries once with Gemma
When Nano fails before producing any output, the system SHALL retry the request with Gemma exactly once.

#### Scenario: Nano fails before output
- **WHEN** Nano fails before any text appears
- **THEN** Gemma answers the same request and the user does not need to act

#### Scenario: Empty chunks before a failure
- **WHEN** Nano sends only empty chunks and then fails
- **THEN** this counts as a failure before output

#### Scenario: Error reported as a response
- **WHEN** Nano reports an error as a response instead of throwing it, before any output
- **THEN** Gemma answers the same request

#### Scenario: Gemma also fails
- **WHEN** Gemma fails during the retry
- **THEN** the error is shown and there is no further automatic retry

### Requirement: Late failure asks the user
When Nano fails after output has started, the system SHALL show the error and offer a "Retry with Gemma" button. It SHALL NOT retry by itself.

#### Scenario: Nano fails after output
- **WHEN** Nano fails after some text has appeared
- **THEN** the text stays visible, the error is shown and "Retry with Gemma" is offered

#### Scenario: User retries
- **WHEN** the user taps "Retry with Gemma"
- **THEN** Gemma answers the same request from the start, without calling Nano

### Requirement: Cancellation does not trigger fallback
The system SHALL NOT start Gemma because the user cancelled a request.

#### Scenario: Cancel before output
- **WHEN** the user cancels while Nano is working and has produced no output
- **THEN** the request ends, Gemma is not called and no error is shown

#### Scenario: Cancel after output
- **WHEN** the user cancels after Nano has produced some output
- **THEN** the request ends and "Retry with Gemma" is not offered

### Requirement: On-device work never moves to the cloud
The system SHALL NOT send an on-device request to a cloud model, whatever fails.

#### Scenario: Both on-device models fail
- **WHEN** Nano and Gemma both fail and the cloud is available
- **THEN** the user sees an error and no cloud request is made

### Requirement: The active model is visible
Screens that use an on-device model SHALL show a badge that names the model handling the request.

#### Scenario: Fallback happens
- **WHEN** a request moves from Nano to Gemma
- **THEN** the badge changes to Gemma

### Requirement: Nano can be simulated in debug builds
Debug builds SHALL offer a simulated Nano that can work, fail before output or fail after output. Release builds SHALL NOT offer it.

#### Scenario: Simulated failure
- **WHEN** a tester selects "fail before output" and sends a request
- **THEN** the app falls back to Gemma as it would with the real Nano

#### Scenario: Simulated model is labelled
- **WHEN** the simulated Nano handles a request
- **THEN** the badge says that it is simulated
