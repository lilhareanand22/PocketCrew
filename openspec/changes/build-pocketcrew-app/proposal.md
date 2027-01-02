# Proposal

## Why

Google's ADK for Kotlin can run agents in the cloud and on the phone, but its samples show each backend separately. PocketCrew shows them working together in one app, with clear fallback and privacy rules.

## What Changes

- Turn the empty Compose project into a seven-part demo app: Home, Cloud Assistant, Offline Gemma, Local Writer, Memory Chat, Crew Mode and an Agent Trace panel.
- Add cloud agents that use Gemini through Firebase AI, on the Gemini Developer API free tier, protected by App Check.
- Let Cloud Assistant use an OpenAI model instead, in debug builds that have the developer's own key.
- Add an on-device Gemma model with a resumable download of about 2.5 GB.
- Add an on-device fallback from Gemini Nano to Gemma. It never falls back to the cloud.
- Add Crew Mode, where a cloud lead calls on-device helpers, and a Private mode that stays on the phone.
- Raise `minSdk` from 24 to 26 and the Java level from 11 to 21. The app will no longer install on Android 7.

Out of scope:

- iOS, tablets and wide-screen layouts
- Accounts, sync and publishing to Google Play
- Creating or editing notes. The app ships with a few sample notes.
- Voice, images and live (bidirectional) agents

## Capabilities

### New Capabilities

- `backend-status`: Shows whether each model backend is ready, and what the user can do if it is not.
- `cloud-assistant`: Cloud chat that manages tasks and asks for approval before deleting one.
- `gemma-runtime`: Downloads, loads, shares and releases the on-device Gemma model.
- `offline-chat`: Chat that runs fully on the phone and can search notes and read the battery level.
- `on-device-fallback`: Chooses between Nano and Gemma, and defines when a failure moves to Gemma.
- `local-writer`: Summarises and rewrites text on the phone.
- `memory-chat`: On-device chat whose history survives an app restart.
- `crew-mode`: Multi-agent runs, with a cloud-led mode and a Private mode.
- `agent-trace`: Shows which agents, backends, tools and fallbacks were used in a run.

### Modified Capabilities

None. The project has no existing specs.

## Impact

- **Code**: The app module gains all of its features. Only the template `MainActivity` and theme exist today.
- **Dependencies**: ADK for Kotlin 2.2.0 (core, Firebase, LiteRT-LM and the KSP processor), ADK ML Kit 2.2.0-beta, Hilt, Firebase AI, Firebase App Check, LiteRT-LM and ML Kit GenAI. Debug builds also use the ADK OpenAI integration 2.2.0.
- **External setup**: The developer needs a Firebase project on the Spark plan, a local `google-services.json` and a registered App Check debug token. OpenAI is optional and needs an API key, with paid credit, in `local.properties`.
- **Device**: The target phone is a Galaxy S24 FE with 8 GB of RAM. Google does not list it as supporting Gemini Nano, so Gemma is the normal path there.
- **Privacy**: Cloud Assistant and Crew Mode send data to Google. When the user chooses OpenAI, Cloud Assistant sends its data to OpenAI instead. All other screens and Private mode do not send prompts or replies off the phone.
