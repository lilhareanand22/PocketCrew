# Spec Delta

## Purpose

Lets the user see what happened behind a reply: which agents ran, where they ran, which tools they called and whether a fallback happened.

## ADDED Requirements

### Requirement: Chat screens offer a trace
Every chat screen SHALL offer a trace panel that lists the steps of the current conversation in order.

#### Scenario: Open the trace
- **WHEN** the user opens the trace panel after a reply
- **THEN** it shows the steps that led to that reply

#### Scenario: Live updates
- **WHEN** the trace panel is open while an agent is working
- **THEN** new steps appear as they happen

### Requirement: The trace shows agents, backends and tools
Each step SHALL show the agent and the backend that ran it. Tool steps SHALL show the tool's name, input and result.

#### Scenario: Tool call
- **WHEN** an agent calls a tool
- **THEN** the trace shows the agent, the tool, its input and its result

#### Scenario: Several agents
- **WHEN** a crew run uses the lead and a helper
- **THEN** the trace shows which steps belong to which agent, and whether each ran in the cloud or on the phone

### Requirement: The trace shows fallbacks and errors
The trace SHALL show each fallback with its reason, and each error.

#### Scenario: Nano was not ready
- **WHEN** Gemma handles a request because Nano was not ready
- **THEN** the trace shows the fallback and the reason

#### Scenario: Nano failed
- **WHEN** a request moves to Gemma after Nano fails
- **THEN** the trace shows the failure and then the switch to Gemma

### Requirement: The trace stays on the phone
The system SHALL NOT save trace content permanently or send it off the phone.

#### Scenario: App restarts
- **WHEN** the app is restarted
- **THEN** traces from earlier runs are gone
