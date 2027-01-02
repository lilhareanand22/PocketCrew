# Hooks and Verification

One command, `verifyAll`, checks the whole project. Claude Code hooks run it on your machine, and GitHub Actions runs it on pull requests and pushes to `main`.

## What was done

| Phase | Result |
|---|---|
| 1. Tools | ktlint, detekt, Android Lint settings and Compose unit test support |
| 2. `verifyAll` | Five checks that run in a fixed order |
| 3. Claude Code hooks | ktlint after each Kotlin edit, `verifyAll` at the end of a turn |
| 4. Docs and CI | Rules in `AGENTS.md` and a GitHub Actions workflow. **The workflow has not run on GitHub yet.** |

## How it fits together

```text
Claude edits a .kt or .kts file in app/ --> ktlint-on-edit.sh --> ktlintCheck
Claude finishes a turn -------------------> verify-on-stop.sh --> verifyAll
Pull request or push to main -------------> verify.yml ---------> verifyAll --continue
You, in a terminal -----------------------> ./gradlew verifyAll
```

| File | Job |
|---|---|
| `build.gradle.kts` | Registers `verifyAllStart` and `verifyAll` |
| `app/build.gradle.kts` | Sets up the tools and the stage order |
| `gradle/libs.versions.toml` | Tool versions |
| `.editorconfig` | ktlint rules |
| `config/detekt/detekt.yml` | detekt rules |
| `.claude/settings.json` | Tells Claude Code when to run each hook |
| `.claude/hooks/ktlint-on-edit.sh` | The hook that runs after an edit |
| `.claude/hooks/verify-on-stop.sh` | The hook that runs at the end of a turn |
| `.github/workflows/verify.yml` | The CI workflow |
| `AGENTS.md` | Tells AI agents what to do when a check fails |

## Commands

Run everything:

```bash
./gradlew verifyAll
```

Run everything and show all failures, not just the first:

```bash
./gradlew verifyAll --continue
```

Fix most formatting problems automatically:

```bash
./gradlew :app:ktlintFormat
```

On Windows, use `gradlew.bat` in place of `./gradlew`.

## The tools

| Tool | Version |
|---|---|
| ktlint Gradle plugin | 15.0.1 |
| ktlint engine | 1.8.0 |
| detekt | 2.0.0-alpha.8 |
| JUnit | 4.13.2 |
| Robolectric | 4.18.1 |
| Espresso | 3.7.0 |

They were tested with Gradle 9.6.0, AGP 9.5.3 and Kotlin 2.2.10. Gradle runs on JDK 21, which is set in `gradle/gradle-daemon-jvm.properties`.

### ktlint: formatting

- It uses the `ktlint_official` style.
- `@Composable` functions may start with a capital letter.

### detekt: static analysis

`detekt.yml` holds only the differences from detekt's default rules:

- `FunctionNaming` and `LongParameterList` ignore `@Composable` functions.
- `MagicNumber` ignores property declarations, the theme folder and the tests.

`source.setFrom("src")` is needed in `app/build.gradle.kts`. By default, detekt skips the `debug`, `release` and `androidTest` folders.

### Android Lint

- Errors fail the build. Warnings are only reported.
- It does not run on release builds.
- AGP says `htmlReport` and `xmlReport` are deprecated, because both reports are now always made. Those two lines can be removed.

### Unit tests

- `isIncludeAndroidResources = true` lets Robolectric tests use the app's resources.
- Robolectric and Compose `ui-test-junit4` are ready for screen tests on the JVM. No such test is in the project yet. A temporary one for `HomeScreen` passed.
- Espresso 3.7.0 is set on purpose. Compose `ui-test` brings in 3.5.0, which crashes on SDK 37.

## verifyAll

| # | Stage | Task | Fails on |
|---|---|---|---|
| 1 | Formatting | `:app:ktlintCheck` | Style errors in Kotlin sources and `app/*.gradle.kts` |
| 2 | Static analysis | `:app:detekt` | Code smells, high complexity and likely bugs |
| 3 | Compile | `:app:assembleDebug` | Code that does not compile |
| 4 | Unit tests | `:app:testDebugUnitTest` | A failing local test |
| 5 | Android Lint | `:app:lintDebug` | Lint errors |

- `verifyAll` uses `dependsOn` to include the stages.
- `app/build.gradle.kts` uses `mustRunAfter` to order them. This sets only the order, so you can still run one stage alone.
- It works with the configuration cache and parallel execution.
- Without `--continue`, Gradle stops at the first failure.
- A full run took 34 seconds on the development Mac. With no changes it took about 1 second.

## The Claude Code hooks

The hooks need `bash` and `jq`.

### After an edit: `ktlint-on-edit.sh`

1. Claude Code sends the edited file's path as JSON.
2. The script stops if the file is not a `.kt` or `.kts` file in `app/`.
3. It runs `:app:ktlintCheck`.
4. If that fails, it sends Claude the file, line and rule. If it passes, it prints nothing.

It runs only after the Edit and Write tools. Files changed by a shell command are caught by the next hook.

### At the end of a turn: `verify-on-stop.sh`

1. The script stops if Claude is already continuing because of a Stop hook. This prevents a loop.
2. It makes one checksum from the build files: `app`, `config`, `gradle`, `*.kts` and `gradle.properties`.
3. It stops if the checksum matches the one in `.claude/.last-verified`.
4. It runs `verifyAll --continue` and saves the new checksum.
5. If a check fails, it sends Claude the log and tells it to report the failure and wait for you.

Good to know:

- **A failure is reported once.** The checksum is saved even when a check fails. The hook then stays quiet until a file changes, so no message does not always mean the build passes.
- **Your own edits count too.** The hook checks the whole project, not only Claude's changes.
- **To force a new check,** delete `.claude/.last-verified` or run `verifyAll` yourself.

### What git shares

`.gitignore` shares `.claude/settings.json` and `.claude/hooks/`. Other files in `.claude/` stay on your machine.

## CI

`.github/workflows/verify.yml` runs on every pull request and on pushes to `main`.

- It runs `./gradlew verifyAll --continue` on Ubuntu 24.04 with JDK 21.
- It can only read the repository.
- It caches Gradle downloads.
- If a check fails, it uploads `app/build/reports/` and `app/build/test-results/` as `verification-reports`.
- It needs no secrets. The app builds without `google-services.json`.

## When a check fails

| Stage | Where to look |
|---|---|
| Formatting | `app/build/reports/ktlint/` |
| Static analysis | `app/build/reports/detekt/detekt.html` |
| Compile | The Gradle output |
| Unit tests | `app/build/reports/tests/testDebugUnitTest/index.html` |
| Android Lint | `app/build/reports/lint-results-debug.html` |

AI agents must not fix a `verifyAll` failure on their own. They summarize it, show the log and wait for approval.

## Changes to existing code

The new rules found about 250 ktlint violations and 13 detekt findings. All were fixed without baselines or weaker rules. This changed 35 Kotlin files, and almost all of it is formatting.

| File | Change |
|---|---|
| `trace/TraceMapper.kt` | `toTraceRows` was split in two to reduce its `return` statements. The logic is the same. |
| `cloud/CloudViewModel.kt`, `home/HomeViewModel.kt`, `ondevice/MlKitNanoClient.kt` | The caught exception is now named `expected`, which detekt accepts for a deliberate broad catch |
| `ExampleUnitTest.kt`, `ExampleInstrumentedTest.kt` | The wildcard import was replaced |

The catches in `HomeViewModel` and `MlKitNanoClient` still do not log the error.

## What was tested

Temporary errors were used to prove that each check can fail. They have been removed.

| Check | Passes on good code | Fails on bad code |
|---|---|---|
| ktlint | Yes | Yes, in all five source folders and the Gradle script |
| detekt | Yes | Yes, in all five source folders |
| Compile | Yes | Yes |
| Unit tests | Yes, all 37 | Yes |
| Android Lint | Yes, with 21 warnings | Yes |
| ktlint hook | Yes | Yes, also on a real edit |
| Stop hook | Yes, also in a real session | Yes, with sample JSON |

Both hooks also skip when they should: for a non-Kotlin file, an unchanged project and `stop_hook_active: true`.

## Still open

- The workflow has not run on GitHub. Its cache and report upload are not proven yet.
- The app was not run on a device after the formatting cleanup.
- The instrumented test was not run.
- The Stop hook has not reported a real failure in a live session.
