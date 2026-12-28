# Spec Delta

## Purpose

Tells the user which model backends are ready on this phone, and what to do when one is not.

## ADDED Requirements

### Requirement: Home shows each backend's status
The Home screen SHALL show a separate status for the cloud, Gemini Nano and Gemma.

#### Scenario: Home opens
- **WHEN** the user opens the app
- **THEN** Home shows the current status of the cloud, Nano and Gemma

#### Scenario: Status changes
- **WHEN** a backend's status changes while Home is open
- **THEN** Home shows the new status without a restart

### Requirement: An unavailable backend explains itself
The system SHALL give a plain reason for each unavailable backend, and an action when one exists.

#### Scenario: Cloud is not set up
- **WHEN** the app was built without a Firebase configuration
- **THEN** Home says the cloud is not set up, and the on-device features still work

#### Scenario: Phone is offline
- **WHEN** the phone has no network connection
- **THEN** Home shows the cloud as offline and leaves the on-device statuses unchanged

#### Scenario: Nano is not supported
- **WHEN** the phone does not support Nano
- **THEN** Home says Nano is not supported and that Gemma will be used instead

#### Scenario: Gemma is not downloaded
- **WHEN** the Gemma model is not on the phone
- **THEN** Home offers to download it and shows the download size

### Requirement: Nano downloads only on request
The system SHALL NOT download Nano unless the user asks for it.

#### Scenario: Nano can be downloaded
- **WHEN** Nano is supported but not yet downloaded
- **THEN** Home offers the download and does not start it by itself
