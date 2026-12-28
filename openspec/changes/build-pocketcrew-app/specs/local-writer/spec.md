# Spec Delta

## Purpose

Helps the user shorten or improve a piece of text without sending it off the phone.

## ADDED Requirements

### Requirement: Summarise and rewrite text
The Local Writer SHALL summarise or rewrite text that the user enters.

#### Scenario: Summarise
- **WHEN** the user enters text and chooses Summarise
- **THEN** a shorter version of the text appears

#### Scenario: Rewrite
- **WHEN** the user enters text and chooses Rewrite
- **THEN** a reworded version of the text appears and the original is kept

#### Scenario: Empty text
- **WHEN** no text has been entered
- **THEN** Summarise and Rewrite cannot be started

### Requirement: Writing stays on the phone
The Local Writer SHALL use only on-device models.

#### Scenario: Offline
- **WHEN** the phone is offline and an on-device model is ready
- **THEN** Summarise and Rewrite still work

### Requirement: Text length is limited
The system SHALL tell the user when text is too long for the on-device model, before it starts.

#### Scenario: Text is too long
- **WHEN** the user enters more text than the limit
- **THEN** the app shows the limit and does not start the request
