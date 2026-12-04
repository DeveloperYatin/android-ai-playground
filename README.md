# Android AI Playground

A modern Jetpack Compose & Firebase AI Logic (Gemini) Android playground built to explore **streaming inference**, **LLM token sampling**, and **prompt engineering** in a clean, testable architecture.

[![Android](https://img.shields.io/badge/Android-API%2024%E2%80%9337-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Firebase AI](https://img.shields.io/badge/Firebase%20AI-Gemini-FFCA28?logo=firebase&logoColor=black)](https://firebase.google.com/docs/ai-logic)

---

## Features & Screens

### 1. Gemini Prompt Screen (`ui/prompt`)
Interactive prompt runner backed by the Firebase AI Logic SDK (`GenerativeBackend.googleAI()`):
- **Pre-flight token counting** via `countTokens` before streaming starts.
- **Real-time streaming responses** with live **TTFT (Time To First Token)** and total elapsed duration metrics.
- **Resilient retry & model fallback** across `gemini-2.5-flash` -> `gemini-3.5-flash-lite` -> `gemini-3.5-flash` on transient `503`/overload, `429`/quota, or server errors (with cancellation support).
- **Thinking budget/level tuning** (`thinkingBudget = 0` for Gemini 2.5, `ThinkingLevel.MINIMAL` for Gemini 3.5).

### 2. Sampling Playground (`ui/sampling`)
Interactive offline visualizer demonstrating how LLM decoding parameters shape token selection:
- **Temperature (`0.1` – `2.0`)**: Softmax logit scaling to sharpen or flatten candidate probabilities.
- **Top-K (`1` – `6`)**: Keeps only the top `K` highest-probability candidate words.
- **Top-P (`0.1` – `1.0`)**: Nucleus filtering based on cumulative probability mass.
- **20-Draw Simulation**: Samples 20 weighted draws from the shortlisted distribution and displays live hit counts.

### 3. Code Roast Screen (`ui/roast`)
A prompt-engineering showcase that compares three prompting strategies on Kotlin snippets using `gemini-3.5-flash-lite`:
- **Prompt Styles (`Style`)**:
  - `PLAIN` — No system instruction.
  - `PERSONA` — Senior Android engineer persona (`Prompts.persona`).
  - `EXAMPLES` — Persona + few-shot input/output examples (`Prompts.examples`) enforcing a `Roast:` / `Fix:` / `Score:` format.
- **Structured Output Parsing (`RoastParser`)**: Extracts the roast, Kotlin fix (stripping Markdown fences), and `0–10` score, with graceful fallback to plain streamed text.
- **Shareable Roast Card**: Renders a styled roast card with animated score badge, captures it via Compose `GraphicsLayer` (`toImageBitmap()`), and shares it as a PNG using `FileProvider`.

---

## Tech Stack

- **Language & Build**: Kotlin `2.3.20`, Android Gradle Plugin `9.0.1`, JVM 17, `compileSdk` / `targetSdk` 37, `minSdk` 24
- **UI**: Jetpack Compose (BOM `2026.03.01`), Material 3, Edge-to-Edge
- **Navigation**: Jetpack **Navigation 3** (`androidx.navigation3`, `@Serializable` `NavKey` routes)
- **AI & Backend**: Firebase BoM `35.2.0` (`firebase-ai`, `firebase-appcheck-debug`)
- **Testing**: JUnit 4, `kotlinx-coroutines-test`, Compose UI Test (`ui-test-junit4`), AndroidX Test

---

## Project Structure

```text
app/src/
├── main/kotlin/com/example/ailearning/
│   ├── MainActivity.kt                  # Edge-to-edge host & App Check initialization
│   ├── Navigation.kt & NavigationKeys.kt # Navigation 3 back stack & routes
│   ├── data/DataRepository.kt           # Starter repository sample
│   └── ui/
│       ├── main/                        # Starter template screen & ViewModel
│       ├── prompt/                      # Gemini streaming, fallback, TTFT metrics
│       ├── sampling/                    # Temperature / Top-K / Top-P playground
│       ├── roast/                       # Code roast styles, parser & shareable card
│       └── theme/                       # Material 3 colors, typography & theme
├── debug/ & release/                    # Build-variant AppCheckSetup
├── test/                                # JVM unit tests (ViewModels, Sampler, RoastParser)
└── androidTest/                         # Compose UI instrumented tests
```

---

## Local Setup

Sensitive Firebase configuration files are intentionally excluded from version control (`.gitignore`). Before building locally:

1. **Firebase Project & `google-services.json`**
   - Create/select a Firebase project in the Firebase Console and enable **Firebase AI Logic** (Gemini Developer API).
   - Register an Android app with package name `com.devyatin.ailearning`.
   - Download `google-services.json` and place it at:
     ```text
     app/google-services.json
     ```

2. **Firebase App Check Debug Token (`local.properties`)**
   - `app/build.gradle.kts` reads `firebase.appcheck.debug.token` from `local.properties` for debug builds:
     ```properties
     sdk.dir=/path/to/Android/sdk
     firebase.appcheck.debug.token=YOUR_DEBUG_TOKEN_UUID
     ```
   - Register that debug token in **Firebase Console → App Check** so debug requests succeed.

3. **Build & Run**
   ```bash
   ./gradlew assembleDebug
   ```

---

## Running Tests

- **Unit tests** (`PromptViewModelTest`, `SamplingViewModelTest`, `SamplerTest`, `RoastViewModelTest`, `RoastParserTest`, `MainScreenViewModelTest`):
  ```bash
  ./gradlew testDebugUnitTest
  ```
- **Instrumented Compose UI tests** (requires an emulator or connected device):
  ```bash
  ./gradlew connectedDebugAndroidTest
  ```

---

## Automated Releases (SemVer)

This repository uses [`.github/workflows/release.yml`](.github/workflows/release.yml) to automate [Semantic Versioning](https://semver.org/) (`vMAJOR.MINOR.PATCH`) on pushes to `main` based on [Conventional Commits](https://www.conventionalcommits.org/):

| Commit Prefix / Footer | Bump | Example (`2.6.9` →) |
| :--- | :--- | :--- |
| `BREAKING CHANGE:` or `type!:` (e.g. `feat!:`, `refactor!:`) | **MAJOR** (resets `MINOR` and `PATCH` to `0`) | `3.0.0` |
| `feat:` / `feat(scope):` | **MINOR** (resets `PATCH` to `0`) | `2.7.0` |
| `fix:`, `perf:`, `refactor:` | **PATCH** | `2.6.10` |
| `docs:`, `chore:`, `ci:`, `test:`, `style:` | No release | — |

When a release-worthy commit reaches `main` (or via manual **Actions → SemVer Release → Run workflow**):
1. Updates `versionCode` (`+1`) and `versionName` in `app/build.gradle.kts`.
2. Commits `chore(release): vX.Y.Z [skip ci]` and creates an annotated git tag `vX.Y.Z`.
3. Publishes a **GitHub Release** with auto-generated release notes.

