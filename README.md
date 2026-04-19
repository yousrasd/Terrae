# Terrae

Terrae is an Android app for reporting trash hotspots and coordinating cleanup. Users can capture or select a photo, let Gemini classify the severity, publish the report to a shared map and feed, and earn points and badges by contributing cleanups.

## What the app does

- **Report trash**
  - Start from the map 
  - Choose **Camera** or **Gallery**
  - Run Gemini image analysis
  - Confirm and publish the report
- **Browse nearby reports**
  - View reports on the map with severity-colored markers
  - Browse the same data in the feed
  - Open a report detail view from map/feed
- **Track cleanup progress**
  - Open a report
  - Tap **I'll Clean This**
  - Confirm readiness from a bottom sheet before camera capture
  - Validate cleanup with proximity checks, photo proof, and Gemini verification
- **Earn rewards**
  - Reporting and cleaning award points
  - User profile tracks reports, cleans, and badges

## Core product flows

### 1. Report flow
Map -> Report -> Source picker -> Camera/Gallery -> AI analysis -> Confirm -> Feed

### 2. Browse flow
Map markers / map bottom sheet / feed cards -> Detail screen

### 3. Clean flow
Detail -> **I'll Clean This** -> prep bottom sheet -> **I've cleaned it** -> after-clean photo -> AI validation -> points + status update

## Screens

| Screen | Purpose |
| --- | --- |
| Map | Main entry point with trash markers, nearby bottom sheet, and report FAB |
| Feed | Image-first list of reports with quick metadata |
| Report | Capture/select image, run AI analysis, confirm publish |
| Detail | Full report view with status, reward info, and cleanup flow |
| Profile | Points, report/clean counters, badges, and share CTA |

## Screenshots

Screenshots are intentionally omitted for now. The previously available captures no longer matched the current UI, and this environment does not currently have a truthful seeded app state for refreshed content-rich screenshots.

## Architecture

The app follows a lightweight MVVM + use case architecture.

- `data/`
  - Firebase repositories
  - Gemini agents
  - app models
- `domain/`
  - repository interfaces
  - agent interfaces
  - use cases
- `ui/`
  - Compose screens
  - `TerraViewModel`
- `di/`
  - Hilt bindings/providers

### Key implementation rules

- Use cases depend only on domain interfaces
- `TerraViewModel` calls use cases, not Firebase or OkHttp directly
- Hilt provides repository and agent bindings
- Compose + Material3 power the full UI

## Tech stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material3
- **Maps:** Google Maps Compose
- **Backend:** Firebase Firestore, Firebase Storage, Firebase Auth
- **AI:** Gemini via OkHttp
- **DI:** Hilt
- **Async/state:** Coroutines, Flow, StateFlow
- **Images:** Coil
- **Permissions:** Accompanist Permissions
- **Testing:** JUnit, MockK, Turbine, Maestro

## Data model highlights

### `TrashReport`
- `id`
- `userId`
- `lat`, `lng`
- `imageUrl`
- `severity`
- `points`
- `status`
- `createdAt`
- `cleanImageUrl`
- `cleanedByUserId`

### `UserProfile`
- `userId`
- `totalPoints`
- `reportCount`
- `cleanCount`
- `badges`

## Scoring

### Report points
- LOW = 5
- MEDIUM = 10
- HIGH = 20

### Clean points
- LOW = 10
- MEDIUM = 25
- HIGH = 50

## Badges

- First Report
- First Clean
- Earth Warden
- Green Guardian

## Local setup

### Requirements

- Android Studio / Android SDK
- A configured emulator or physical Android device
- Firebase project config
- Gemini API key
- Google Maps API key

### Required local files

- `local.properties`
  - `GEMINI_API_KEY=...`
  - `MAPS_API_KEY=...`
  - optional: `ENABLE_DEBUG_APP_CHECK=true`
- `app/google-services.json`

### Build

```bash
./gradlew assembleDebug
```

### Install on emulator

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew installDebug
```

### Install on physical device

```bash
ANDROID_SERIAL=<device-id> ./gradlew installDebug
```

## Testing and QA

### Unit tests in use

- Use case tests
- Repository tests
- ViewModel state transition tests

Example focused runs:

```bash
./gradlew testDebugUnitTest --tests com.coderystack.terrae.ui.viewmodel.TerraViewModelTest
./gradlew testDebugUnitTest --tests com.coderystack.terrae.data.repository.TrashRepositoryTest
```

### Maestro coverage

Current Maestro flows include:

- `maestro/flows/s8_map_screen.yaml`
- `maestro/flows/s9_feed_screen.yaml`
- `maestro/flows/s10_report_screen.yaml`
- `maestro/flows/s12_profile_screen.yaml`
- `maestro/flows/navigation_smoke.yaml`
- `maestro/flows/report_gallery_cancel.yaml`

Run them sequentially for best stability:

```bash
maestro test -s 1 maestro/flows/
```
 
## Repository notes

- Project plan and bug tracker live in `.github/plan.md`
- Android implementation guidance lives in `.github/agents/android-implementor.agent.md`
- Maestro screenshots are stored in `maestro/screenshots/`
