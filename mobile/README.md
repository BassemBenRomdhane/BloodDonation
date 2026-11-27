# Don du Sang – Donor app (Android, Kotlin + Jetpack Compose)

Mobile app for blood donors: sign up, receive and answer blood requests from hospitals, log donations, get reminders.

## Run
- Offline demo (no server): `fakeBackend=true` in `gradle.properties`. Demo account: `donor@don.tn` / `Donor123`.
- Real backend: `fakeBackend=false` and set `apiBaseUrl` (emulator: `http://10.0.2.2:8081/`).
- Tests: `./gradlew test`

## Where each criterion of the evaluation grid is covered

| Criterion | Where to look |
|---|---|
| **A. Compose UI** | `ui/*` – every screen is Compose (Material 3), shared components in `ui/components/Common.kt`, theme in `ui/theme/Theme.kt`, state with `ViewModel` + `StateFlow` |
| **B. Navigation and parameters** | Two activities: `MainActivity` (auth graph with argument `registered` in `ui/navigation/AppRoot.kt`, bottom bar in `DonorHost.kt`) and `RequestDetailActivity`. **Explicit intent** with extras: `RequestsScreen.kt` calls `RequestDetailActivity.intent(context, request)` (extras `EXTRA_REQUEST_ID` Long + `EXTRA_HOSPITAL_NAME` String), read in `RequestDetailActivity.onCreate`. **Implicit intents**: call `ACTION_DIAL`, directions `ACTION_VIEW geo:`, share `ACTION_SEND` (`RequestDetailScreen.kt`, `RequestsScreen.kt`) |
| **C. Menus** | Overflow menu (three dots) in the top bar `BrandTopBar` (`Common.kt`) fed by `DonorHost.kt`: Learn, Settings, Log out (with confirmation); bottom `NavigationBar`; drop-down selectors (`DropdownField`) |
| **D. Lists** | `LazyColumn` with stable keys: blood requests (`RequestsScreen.kt`, filters + sort + tap for detail) and donation history (`DonationsScreen.kt`, search + sort + delete) |
| **E. REST with Retrofit** | `data/remote/DonApi.kt` (GET/POST/PUT/DELETE, path parameters, JWT interceptor, error mapping `apiCall`), repositories in `data/repository/`, wiring in `AppContainer.kt` |
| **F. DataStore** | `data/local/SessionStore.kt` (session), `data/local/LocalStore.kt` (donation log, reminders, card, lock) |
| **G. Quality** | Layers UI / data / util, repositories behind interfaces (fake + remote), pure rules unit-tested in `app/src/test`, loading/error/empty states on every list |
| **H. Data security** | JWT **access token + refresh token** (`data/local/SessionStore.kt`), both encrypted with AES-256/GCM in the Android Keystore (`util/TokenCipher.kt`). On a 401 the OkHttp `TokenAuthenticator` (`data/remote/DonApi.kt`, wired in `AppContainer.kt`) calls `POST /api/auth/refresh`, saves the new pair and retries; if the refresh token is expired the session is cleared and the donor returns to login. Also: biometric app lock (`lock/`), HTTPS-only in release (clear text allowed in the debug manifest only), `allowBackup=false`, no body logging, R8 shrinking, input validation (`util/Validators.kt`) |
| **I. Extras** | Biometric lock, WorkManager reminders, notifications for hospital offers, GPS sync, emergency card available offline, donor badges, compatibility guide |
