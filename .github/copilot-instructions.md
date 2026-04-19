# Terrae — Copilot Instructions

## What this app is
Android app (Kotlin, Jetpack Compose) for reporting and cleaning trash. Users photo-tag trash spots, Gemini AI analyzes severity, reports appear on a shared map. Cleaning earns points and badges.

## Package & project
- Package: `com.coderystack.terrae`
- Firebase project: `terrae-c65d6`
- Min SDK: 26 | Target SDK: 35
- No signup — anonymous Firebase auth only (silent, no UI)

## Architecture
MVVM with a use case layer:
- `data/` — concrete implementations: `TrashRepository`, `UserRepository`, `ScanAgent` (Gemini via OkHttp)
- `domain/repository/` — interfaces: `ITrashRepository`, `IUserRepository`, `IScanAgent` — use cases depend only on these, never on `data/` directly
- `domain/usecase/` — `SubmitReportUseCase`, `MarkCleanedUseCase`, `GetFeedUseCase`
- `ui/` — Composable screens + `TerraViewModel` (StateFlow, calls use cases only)

Hilt for DI: `@HiltAndroidApp` on `TerraApp`, `@AndroidEntryPoint` on `MainActivity`, `@HiltViewModel` on `TerraViewModel`. Repositories and ScanAgent are bound to their interfaces via a Hilt module. One ViewModel for the whole app.

## Stack
- **UI**: Jetpack Compose + Material3 (light theme)
- **Maps**: Google Maps Compose with custom light mint style
- **Backend**: Firebase Firestore (reports), Firebase Storage (photos), Firebase Auth (anonymous)
- **AI**: Gemini 2.0 Flash via OkHttp (base64 image → severity + description JSON)
- **Async**: Kotlin Coroutines + StateFlow

## Key colors
- Background: `#F0F7F4` | Surface: `#FFFFFF` | Primary: `#2D6A4F` | Secondary: `#52B788`
- Severity — LOW: `#52B788` | MEDIUM: `#F4A261` | HIGH: `#E63946`

## Core data model

**TrashReport** (Firestore: `reports/{id}`)
- `id: String` — Firestore document ID
- `userId: String` — anonymous Firebase UID of reporter
- `lat: Double`, `lng: Double` — location of trash
- `imageUrl: String` — Firebase Storage download URL
- `description: String` — Gemini-generated description
- `severity: Severity` — enum: LOW | MEDIUM | HIGH
- `points: Int` — reward points for cleaning (set at report time based on severity)
- `status: Status` — enum: OPEN | CLEANED
- `createdAt: Long` — epoch millis

**UserProfile** (Firestore: `users/{userId}`)
- `userId: String`
- `totalPoints: Int`
- `reportCount: Int`
- `cleanCount: Int`
- `badges: List<String>` — e.g. ["First Report", "Earth Warden"]

**ScanResult** (in-memory only, not persisted)
- `severity: Severity`
- `description: String`
- `confidence: Float` — 0.0–1.0

**Points**
- Reporting: LOW=5 | MEDIUM=10 | HIGH=20
- Cleaning: LOW=10 | MEDIUM=25 | HIGH=50

**Badges**
- "First Report" — awarded on first submitted report
- "First Clean" — awarded on first cleaned report
- "Earth Warden" — 5 cleans
- "Green Guardian" — 10 cleans

## Screen structure
- **MapScreen** (default): Google Maps + `BottomSheetScaffold` (peek 280dp) + FAB
- **FeedScreen**: `LazyColumn` of reports sorted by distance (Haversine)
- **ReportScreen**: `TakePicture` contract → Gemini scan → confirm/cancel
- **DetailScreen**: report detail + "I'll Clean This" button
- **ProfileScreen**: points, badges, stats, share
- Bottom nav: Map | Feed | Profile

## API keys (from `local.properties`)
- `GEMINI_API_KEY` → `BuildConfig.GEMINI_API_KEY`
- `MAPS_API_KEY` → `AndroidManifest.xml` meta-data
- Firebase config is in `app/google-services.json`

## String resources
- **All user-visible strings in UI layer (Composables) must be defined in `app/src/main/res/values/strings.xml`** and referenced via `stringResource(R.string.key)` — never hardcode text in Composables
- Data-layer constants that also serve as Firestore identifiers (e.g. badge names) must be defined as Kotlin `const val` in a constants object (e.g. `Badges` in `Models.kt`), not in `strings.xml`
- **Badge display names**: `Badges.*` constants are Firestore keys (stable, English, never translated). The corresponding display strings are in `strings.xml` as `R.string.badge_first_report`, etc. UI must use `stringResource`, never the raw constant value.
- Error/fallback messages in the data layer that never reach the UI directly should also be Kotlin constants, not string resources

## Plan
See `.github/plan.md` for full story breakdown.
