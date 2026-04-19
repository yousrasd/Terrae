# Plan: Terrae — Trash Tagging + Clean Earth App (ACTIVE)

## Firebase
- Project ID: `terrae-c65d6`
- Package: `com.terrae.app`
- `google-services.json` downloaded at `/Users/yousra/Downloads/terrae-google-services.json` — copy to `app/google-services.json`
- Services enabled: Firestore, Storage, Anonymous Auth

## Navigation
- Bottom nav: Map | Feed | Profile
- MapScreen: Google Maps Compose with markers for each TrashReport (color-coded by severity: green=LOW, amber=MEDIUM, red=HIGH)
- Feed remains as a list view alternative
- Map background: custom light mint/sage style via Maps JSON styling
- Bottom sheet on MapScreen: peek height ~280dp showing nearby report count + horizontal card scroll

## Project location
- `/Users/yousra/src/weekendchallenge_april17/terrae/`

---

## Bug Tracker

### Fixed ✅
1. **Feed severity color** — Points pill always showed `TerraPrimary` green regardless of severity → fixed to `severity.toFeedColor()`
2. **Feed missing images** — `Box` outer container caused description to overlay photo → changed to `Column`
3. **Feed AI text too verbose** — Feed cards showed the Gemini-generated description even though the feed should focus on the photo and quick metadata → removed the description block from `FeedScreen` cards and tightened the remaining metadata spacing
4. **FAB source picker missing** — Camera launched immediately on tap with no source choice → added `ModalBottomSheet` (Camera / Gallery)
5. **Redundant gallery button in ReportScreen** — "Choose from Gallery" shown in Idle state after source already chosen at FAB → removed
6. **No blue dot on map** — `isMyLocationEnabled` was always false → tied to location permission state
7. **Built-in locate button at wrong inset position** — disabled built-in Maps button, added custom FAB above camera FAB
8. **Custom locate FAB too large** → replaced with `SmallFloatingActionButton`
9. **No compass button** → added `SmallFloatingActionButton` with `Explore` icon above locate-me FAB
10. **Fresh-install reports missing on a new phone** — feed listener attached before anonymous Firebase auth existed, so a new device could see no reports → `TrashRepository.getFeed()` now signs in anonymously first and only attaches the Firestore listener after auth is available
11. **Clean confirmation crash** — tapping **"I've cleaned it"** launched the clean-photo camera without the permission flow used elsewhere → `DetailScreen` now requests/checks `CAMERA` permission before launching the after-clean capture

### Open 🐛
1. **Compass is a no-op** — tapping compass does not reset bearing to true north; Google Maps Compose doesn't expose a bearing setter without a full `CameraUpdate`
2. **Clean feature has no validation** — any user can claim any report as cleaned: no proximity check, no photo proof, no AI verification, no own-report guard → see **S15: Clean Validation** below

---

## Stories

### Phase 0 — Foundation *(do first, blocks everything)*

**S0: Build scaffold**
**Status: ✅ DONE**
- Update `settings.gradle.kts` — include `:app`, apply google-services plugin
- Update root `build.gradle.kts` — classpaths: google-services, kotlin-android
- Update `gradle/libs.versions.toml` — all versioned deps (Compose BOM, Firebase, Maps Compose, Coroutines, OkHttp, etc.)
- Update `gradle/wrapper/gradle-wrapper.properties` — Gradle 8.x distributionUrl
- Update `app/build.gradle.kts` — plugins, namespace `com.terrae.app`, BuildConfig fields (GEMINI_API_KEY, MAPS_API_KEY), all deps
- Copy `google-services.json` from Downloads → `app/google-services.json`
- Verify `./gradlew assembleDebug` passes before proceeding

---

### Phase 1 — Models + Interfaces *(depends on S0)*

**S1: Models** *(depends on S0)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/data/model/Models.kt`
- Data classes: `TrashReport`, `UserProfile`, `ScanResult`
- `TrashReport`: id, userId, lat, lng, imageUrl, description, severity (LOW/MEDIUM/HIGH), points, status (OPEN/CLEANED), createdAt

**S2: Domain interfaces** *(depends on S1)*
**Status: ✅ DONE**
- `domain/repository/ITrashRepository.kt` — `submitReport`, `getFeed`, `markCleaned`
- `domain/repository/IUserRepository.kt` — `getProfile`, `addPoints`, `checkAndAwardBadges`
- `domain/agent/IScanAgent.kt` — `scan(bitmap): ScanResult`
- Use cases depend only on these — never import from `data/` directly

**S3: ScanAgent** *(depends on S2, parallel with S4 and S5)*
**Status: ✅ DONE**
- `data/agent/ScanAgent.kt` implements `IScanAgent`
- OkHttp POST to Gemini 2.0 Flash generateContent endpoint
- Sends image as base64 `inlineData` + text prompt → returns `ScanResult`

**S4: TrashRepository** *(depends on S2, parallel with S3 and S5)*
**Status: ✅ DONE**
- `data/repository/TrashRepository.kt` implements `ITrashRepository`
- Anonymous auth sign-in on first launch (`currentUser ?: signInAnonymously()`)
- `submitReport` → upload to Firebase Storage → write Firestore doc
- `getFeed(): Flow<List<TrashReport>>` — Firestore snapshot listener
- `markCleaned(reportId)` — update status field

**S5: UserRepository** *(depends on S2, parallel with S3 and S4)*
**Status: ✅ DONE**
- `data/repository/UserRepository.kt` implements `IUserRepository`
- `getProfile(userId): Flow<UserProfile>`
- `addPoints(userId, points)`
- `checkAndAwardBadges(userId)` — "First Report", "First Clean", "Earth Warden" (5 cleans), "Green Guardian" (10 cleans)

---

### Phase 2 — Manifest & Theme *(depends on S0, parallel with Phase 1)*

**S5: Manifest** *(depends on S0)*
**Status: ✅ DONE**
- `app/src/main/AndroidManifest.xml`
- Permissions: CAMERA, INTERNET, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION
- FileProvider for photo URI (authority: `com.terrae.app.fileprovider`)
- `res/xml/file_paths.xml`

**S6: Theme** *(depends on S0)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/ui/theme/` — `Color.kt`, `Theme.kt`, `Type.kt`
- Light: background=#F0F7F4, surface=#FFFFFF, primary=#2D6A4F, secondary=#52B788
- Severity colors: LOW=#52B788, MEDIUM=#F4A261, HIGH=#E63946

---

### Phase 3 — Use Cases *(depends on S2, S3, S4, all parallel)*

**S7a: SubmitReportUseCase** *(depends on S2, S3, S4)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/domain/usecase/SubmitReportUseCase.kt`
- `execute(bitmap, lat, lng)`: call `ScanAgent` → upload photo via `TrashRepository` → save report → call `UserRepository.addPoints` + `checkAndAwardBadges`
- Returns `ScanResult` mid-flow so UI can show preview before final submit

**S7b: MarkCleanedUseCase** *(depends on S3, S4)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/domain/usecase/MarkCleanedUseCase.kt`
- `execute(reportId)`: call `TrashRepository.markCleaned` → `UserRepository.addPoints` + `checkAndAwardBadges`

**S7c: GetFeedUseCase** *(depends on S3)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/domain/usecase/GetFeedUseCase.kt`
- `execute(): Flow<List<TrashReport>>` — delegates to `TrashRepository.getFeed()`

---

### Phase 3b — ViewModel *(depends on S7a, S7b, S7c)*

**S7: TerraViewModel** *(depends on S7a, S7b, S7c)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/ui/viewmodel/TerraViewModel.kt`
- StateFlows: `feedState`, `scanState`, `userState`
- Calls use cases only — no direct Firebase/OkHttp references
- `loadFeed()`, `submitReport(bitmap, lat, lng)`, `markCleaned(reportId)`, `loadProfile()`
- Device location via `FusedLocationProviderClient`

---

### Phase 4 — Screens *(depends on S6 + S7, all parallel)*

**S8: MapScreen** *(depends on S6, S7)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/ui/screens/MapScreen.kt`
- Google Maps Compose (`GoogleMap`) with `BottomSheetScaffold` (peekHeight=280dp)
- Custom map style (light mint/sage JSON)
- `MarkerComposable` per report, color-coded by severity
- Bottom sheet: report count label + `LazyRow` of report preview cards
- FAB (camera icon) bottom-right

**S9: FeedScreen** *(depends on S6, S7)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/ui/screens/FeedScreen.kt`
- `LazyColumn` of `TrashReportCard` (photo, severity badge, description, distance via Haversine)
- Requests location permission on launch

**S10: ReportScreen** *(depends on S6, S7)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/ui/screens/ReportScreen.kt`
- `TakePicture` contract with FileProvider URI
- After capture: calls `submitReport` → shows `ScanResult` → Confirm submits / Cancel discards

**S11: DetailScreen** *(depends on S6, S7)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/ui/screens/DetailScreen.kt`
- Photo, inline static map snippet, severity badge, description, points, status
- "I'll Clean This" CTA → `markCleaned`

**S12: ProfileScreen** *(depends on S6, S7)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/ui/screens/ProfileScreen.kt`
- Points counter, stats row (Reports | Cleans | Badges), badge grid (2-col), Share button

---

### Phase 5 — Navigation & Wiring *(depends on S8–S12)*

**S13: AppNav + MainActivity** *(depends on S8, S9, S10, S11, S12)*
**Status: ✅ DONE**
- `app/src/main/java/com/coderystack/terrae/navigation/AppNav.kt`
- Bottom nav: Map | Feed | Profile
- Routes: `map`, `feed`, `report`, `detail/{reportId}`, `profile`
- `app/src/main/java/com/coderystack/terrae/TerraApp.kt` — `@HiltAndroidApp` Application class
- `app/src/main/java/com/coderystack/terrae/di/AppModule.kt` — Hilt module with `@Binds` for `ITrashRepository`, `IUserRepository`, `IScanAgent`
- `MainActivity.kt` — `@AndroidEntryPoint`, sets content to `AppNav`, handles location permission

---

### Phase 6 — Verification *(depends on S13)*

**S14: Smoke test**
**Status: ✅ DONE**
1. `./gradlew assembleDebug` passes
2. App launches, anonymous auth completes silently
3. Map screen loads with markers from Firestore
4. FAB → camera → take photo → Gemini returns severity
5. Confirm → marker appears on map + card in Feed
6. Tap marker / card → DetailScreen, "I'll Clean This" updates status
7. Profile shows points + badge after first report

---

## Dependency graph

```
S0 (build)
├── S1 (models)
│   ├── S2 (ScanAgent)       ──┐
│   ├── S3 (TrashRepository) ──┼── S7 (ViewModel) ──┬── S8  (MapScreen)
│   └── S4 (UserRepository)  ──┘                    ├── S9  (FeedScreen)
├── S5 (Manifest)             S6 (Theme) ────────────┼── S10 (ReportScreen)
└── S6 (Theme)                                       ├── S11 (DetailScreen)
                                                     └── S12 (ProfileScreen)
                                                              │
                                                         S13 (AppNav)
                                                              │
                                                         S14 (Smoke test)
```

## Key implementation notes
- `ScanAgent`: use `gemini-2.0-flash`, send image as `{ "inlineData": { "mimeType": "image/jpeg", "data": "<base64>" } }` in parts array alongside text prompt
- `TakePicture` contract (simpler than CameraX): `ActivityResultContracts.TakePicture()` with a FileProvider URI
- Points for reporting: LOW=5, MEDIUM=10, HIGH=20
Points for cleaning: LOW=10, MEDIUM=25, HIGH=50
- Badges: "First Report" (1 report), "First Clean" (1 clean), "Earth Warden" (5 cleans), "Green Guardian" (10 cleans)
- Distance calc: Haversine formula on client from device lat/lng vs report lat/lng
- Colors: primary=#2D6A4F, secondary=#74C69D, background=#081C15 (dark), surface=#1B4332

## API keys (from local.properties)
- GEMINI_API_KEY → BuildConfig.GEMINI_API_KEY
- Firebase key is in google-services.json (not in local.properties)

---

### Phase 7 — Clean Validation *(depends on S11, S7b)*

**S15: Clean Validation** *(depends on S11, S7b)*
**Status: 🔲 TODO**

Replace the one-tap "I'll Clean This" with a 4-gate validation flow.

**Gates (in order):**
1. Can't clean your own report
2. Must be within 100m of the report location
3. Must take an after-photo
4. Gemini AI must confirm the photo looks clean (confidence ≥ 0.6)

**Phase A — Data & Agent** *(all parallel)*
- A1. `Models.kt` — add `cleanImageUrl: String = ""` and `cleanedByUserId: String = ""` to `TrashReport`
- A2. `Models.kt` — add `data class CleanVerificationResult(isClean, confidence, reason)` and `sealed class CleanValidationException` (`OwnReport`, `TooFar`, `NotClean`)
- A3. New `domain/agent/ICleanAgent.kt` — `suspend fun verify(bitmap): CleanVerificationResult`
- A4. New `data/agent/CleanAgent.kt` — Gemini OkHttp call (mirror `ScanAgent`); `isClean = true` only if `confidence >= 0.6`
- A5. `ITrashRepository.markCleaned` — extend to `(reportId, cleanImageUrl, cleanedByUserId)`
- A6. `TrashRepository.markCleaned` — write new fields to Firestore

**Phase B — Use Case** *(depends on A)*
- B1. Rewrite `MarkCleanedUseCase.execute(report, cleanerUserId, bitmap, deviceLat, deviceLng)`:
  - Gate 1: own-report → throw `OwnReport`
  - Gate 2: Haversine > 100m → throw `TooFar`
  - Gate 3: `cleanAgent.verify(bitmap)` → throw `NotClean` if rejected
  - Gate 4: upload photo to `cleanPhotos/{reportId}.jpg` → get URL
  - Finalize: `trashRepo.markCleaned(…)` + `userRepo.addPoints / incrementCleanCount / checkAndAwardBadges`

**Phase C — ViewModel** *(depends on B)*
- C1. Add `CleanFlowState` sealed class: `Idle | PhotoRequired | Verifying | Rejected(reason) | Error(messageRes) | Completed(pointsEarned)`
- C2. Add to `TerraViewModel`:
  - `requestClean(report)` — synchronous guards using `_deviceLocation`; emit `PhotoRequired` or `Error`
  - `verifyAndConfirmClean(bitmap, report)` — emit `Verifying` → call use case → `Completed` or `Rejected`/`Error`
  - `resetCleanFlow()` — emit `Idle`

**Phase D — UI** *(depends on C)*
- D1. Rework `DetailScreen` "I'll Clean This" section driven by `cleanFlowState`:
  - `Idle` → existing button, tap calls `requestClean`
  - `PhotoRequired` → `LaunchedEffect` launches camera (same `TakePicture` + FileProvider pattern as `ReportScreen.kt`) → on result calls `verifyAndConfirmClean`
  - `Verifying` → spinner + "Verifying with AI…"
  - `Rejected` → rejection card + "Try Again" button
  - `Error` → snackbar
  - `Completed` → snackbar "Cleaned! You earned X points."

**Phase E — DI & Strings** *(parallel with D)*
- E1. `AppModule.kt` — `@Binds ICleanAgent → CleanAgent`
- E2. `strings.xml` — add: `clean_verifying`, `clean_rejected`, `error_own_report`, `error_too_far`, `btn_retry_clean`, `clean_success`, `cd_clean_photo`

**Decisions:**
- Location source: `viewModel.deviceLocation` (already tracked); null → block with "Location unavailable"
- Photo uploaded to Storage **only after** AI approves (no wasted writes on rejections)
- `verifyAndConfirmClean` is atomic — no separate confirm tap after AI approval
