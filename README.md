# SolarScope — Solar Energy Potential Dashboard

**QCells Mobile Developer Technical Assessment — Android Submission**

SolarScope is a standalone Android app that lets users discover the solar energy
potential of cities worldwide. It fetches real UV index, cloud cover, temperature,
and 7-day forecast data from the Open-Meteo API (free, no API key required),
computes a proprietary solar score for each location, and presents everything
through a polished dark-themed Material 3 interface with a three-tab bottom
navigation.

---
<h2 align="center">App Screenshots</h2>

<p align="center">
  <img alt="Home" src="https://github.com/user-attachments/assets/558aa20b-d55d-4cc1-8967-63df49b5215c" width="200" hspace="10"/>
  <img alt="Details" src="https://github.com/user-attachments/assets/a249e971-84c8-4a4e-a6cb-633bff1c70e1" width="200" hspace="10"/>
  <img alt="Favorites" src="https://github.com/user-attachments/assets/1ce8caf4-5259-4278-83a1-7f0ed8961faf" width="200 hspace="10"/>
  <img alt="Settings" src="https://github.com/user-attachments/assets/e03355e7-3f42-4854-84c7-00b7ceebeadb" width="200" hspace="10"/>
</p>

-------
## 1. Project Introduction & Setup

### Prerequisites

| Tool | Minimum version |
|------|----------------|
| Android Studio | Iguana 2023.2.1 or newer |
| JDK | 17 |
| Android SDK | API 34 (target), API 24 (minimum) |
| Gradle | 8.9 (wrapper included) |

### No API Key Required

SolarScope uses **Open-Meteo** — a completely free, open-source weather API
with no registration, no key, and no rate limits for reasonable usage.

| Endpoint | Purpose |
|----------|---------|
| `api.open-meteo.com` | Current conditions: temperature, UV index, cloud cover, 7-day forecast |
| `geocoding-api.open-meteo.com` | City search: 200,000+ world cities, state + country included |

### Setup Steps

1. Unzip the project and open the `SolarScope/` folder in Android Studio.
2. On first open Android Studio will prompt to generate the Gradle wrapper jar —
   click **OK**, or run once from the terminal:
   ```bash
   gradle wrapper --gradle-version 8.9
   ```
3. Wait for Gradle sync to finish (~2 min on first run).
4. Select the `app` run configuration, pick an emulator or device running
   **API 24+**, and hit **Run ▶**.

The app pre-loads 15 seed cities instantly from built-in offline data, then
silently refreshes them with live weather in the background.

---

## 2. Features

All four required features from the assessment spec are implemented.

### 2.1 Data List Interaction

**Browse mode** (empty search bar)
- 15 pre-seeded cities display immediately from Room DB — no network call
  needed on first launch.
- Each row shows city name, state + full country name (e.g. "London, England,
  United Kingdom"), live weather description, temperature in the user's chosen
  unit, and the solar score badge.
- Tap any row to open the full-screen Detail view.

**Search mode** (user is typing)
- `CitySearchPagingSource` calls the Open-Meteo Geocoding API with a 300 ms
  debounced query.
- Results load **10 at a time** via Paging 3. Scrolling to the bottom
  automatically fetches the next page with an inline `CircularProgressIndicator`.
- A "Failed to load more / Retry" row appears on append errors.
- Each result fetches live weather from Open-Meteo (temperature, UV, cloud
  cover) and caches it in Room.

**Location keys are unique** — each city uses the Open-Meteo geocoding API's
own integer ID (`geo_${city.id}`) rather than a name+country string, preventing
duplicate-key crashes for cities with identical names in the same country (e.g.
multiple Hyderabads in Pakistan).

### 2.2 Search & Filtering

- **Real-time search** — debounced 300 ms via Kotlin Flow on a dedicated
  `_query` StateFlow; only the query is debounced, not the whole UI state.
- **Rating filter chips** — All / Excellent / High / Moderate, shown only in
  browse mode; filter applied in `GetSolarLocationsUseCase`.
- **Sort order** — Solar score ↓, Name A–Z, Temperature ↓ — persisted to
  DataStore and reactive across all screens.
- **Temperature unit** — Celsius / Fahrenheit toggle in Settings. All
  temperature displays (Home rows, Favorites cards, Detail metrics, forecast
  chart) update instantly via `TemperatureUnit` flowing through each ViewModel.

### 2.3 Data Persistence & State Management

- **Favorites** — stored in Room via `isFavorite` on `LocationEntity`. Toggle
  from the heart on every Home row, the heart on every Favorites row, and the
  heart in the Detail screen top bar.
- **Local cache** — every API response is written to Room. Entries ≤ 30 minutes
  old are served without a network call (stale-while-revalidate in
  `SolarRepositoryImpl`).
- **Offline seed data** — 15 hardcoded `LocationEntity` rows with realistic
  values are written to Room on first launch so the app is never empty before
  the first network call.
- **User preferences** — temperature unit + default sort order stored in
  DataStore Preferences, exposed as `Flow<UserPreferences>` and consumed
  reactively by every ViewModel that displays temperature.
- **State management** — every ViewModel exposes a single
  `MutableStateFlow<UiState>` updated imperatively via `onEach { }.launchIn()`,
  no nested `combine()` bundling classes needed.

### 2.4 Network & Error Handling

- **`NetworkMonitor`** — wraps `ConnectivityManager` as a `callbackFlow<Boolean>`.
  Emits offline/online transitions; triggers an auto-refresh on reconnect and
  shows an offline banner.
- **`Resource<T>`** sealed class — `Loading`, `Success<T>`, `Error` wraps all
  async results; raw exceptions never reach the UI layer.
- **Error states** — full-screen error + retry on initial load failure,
  row-level retry on paging append failure.
- **Graceful offline search** — `CitySearchPagingSource` catches `IOException`
  and falls back to `dao.searchByName()` from the Room cache.
- **Snackbar feedback** — errors and refresh results surface via
  `snackbarMessage: String?` in `HomeUiState`; a single
  `LaunchedEffect(state.snackbarMessage)` collects it, no Channel needed.
- **Refresh button feedback** — the refresh `IconButton` in the top bar swaps
  to a `CircularProgressIndicator` while `isRefreshing` is true, and is
  disabled to prevent duplicate calls.

---

## 3. UI & Navigation

### 3.1 Bottom Navigation

Three persistent tabs managed by `MainScreen` + a nested `NavHost`:

| Tab | Screen | Contents |
|-----|--------|----------|
| 🏠 Home | `HomeScreen` | Browse/search cities, favorites cards, filter chips |
| ♥ Favorites | `FavoritesScreen` | Saved cities with heart toggle, count in title |
| ⚙ Settings | `SettingsScreen` | Preferences + live app metrics + reference scales |

The Detail screen is a full-screen route on the **root** `NavHostController` —
it pushes over the tab bar entirely so the bottom nav disappears.

Tab state is preserved across switches via `saveState = true` /
`restoreState = true` on each `navigate()` call.

### 3.2 Type-Safe Navigation

All routes use `@Serializable` classes instead of raw strings, eliminating
typo bugs that would compile but crash at runtime:

```kotlin
@Serializable object MainRoute
@Serializable data class DetailRoute(val locationId: String)

// Tab routes
@Serializable object HomeRoute
@Serializable object FavoritesRoute
@Serializable object SettingsRoute
```

Navigation calls pass typed objects: `rootNav.navigate(DetailRoute(id))`.
Arguments are extracted with `backStackEntry.toRoute<DetailRoute>()`. No
`navArgument()`, no `NavType` declarations, no string template parsing.

### 3.3 Settings Screen

The Settings tab contains four cards:

- **App Metrics** — live city count, favorites count, last refresh timestamp,
  "Refresh all" button with a `CircularProgressIndicator`.
- **Temperature Unit** — Material 3 `SingleChoiceSegmentedButtonRow`
  (°C / °F), written to DataStore immediately.
- **Sort Order** — radio group persisted to DataStore.
- **Solar Score Scale** — bar chart explaining Excellent/High/Moderate/Low
  bands with the formula.
- **UV Index Reference** — colour-coded badge rows for each UV band.
- **About** — data sources, architecture summary, app version.

---

## 4. Architecture

## 4.1 Project structure

```
SolarScope/
├── app/
│   └── src/main/java/com/solarscope/
│       ├── MainActivity.kt
│       ├── SolarScopeApp.kt
│       └── navigation/SolarScopeNavGraph.kt
├── core/
│   ├── common/        — Constants
│   ├── domain/        — models, repositories, use cases (pure Kotlin)
│   ├── ui/            — theme, shared composables
├── data/
│   ├── network/       — Retrofit, DTOs, NetworkMonitor
│   └── database/      — Room, DataStore, paging,repo impls
├── feature/
│   ├── home/          — HomeScreen + HomeViewModel
│   ├── detail/        — DetailScreen + DetailViewModel
│   └── favorites/     — FavoritesScreen + FavoritesViewModel
│   └── Settings/      — SettingsScreen + SettingsViewModel
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
└── settings.gradle.kts
```

**7 modules total.** The domain layer (models, use cases, repository interfaces)
lives inside `:core` alongside the UI components. Logical separation is
maintained through package naming — `core.domain.*` vs `core.ui.*` — without
the overhead of a separate Gradle module at this project's scale.

`:data` handles all I/O: two Retrofit instances (weather + geocoding),
Room database, DataStore, and `CitySearchPagingSource`.

### 4.2 Dependency Rules

```
:feature:home   →  :core, :data          (needs CitySearchPagingSourceFactory)
:feature:*      →  :core                 (other features: domain + UI only)
:core           →  (no project deps)     (self-contained)
:data           →  :core                 (implements repo interfaces from core.domain)
:app            →  :core, :data, all features
```

Feature modules never depend on each other. `:core` has zero project-module
dependencies.

### 4.3 MVVM + Repository Pattern

```
Composable (UI)
    ↕  collectAsStateWithLifecycle / collectAsLazyPagingItems
ViewModel (StateFlow + Channel for one-shot events)
    ↕  Use cases
Repository interface (core:domain)
    ↕  Hilt-bound implementation
SolarRepositoryImpl (core:database)  ←→  Room DB + DataStore
    ↕
WeatherApiService / GeocodingApiService (core:network)  →  Open-Meteo
```

### 4.4 Solar Score Algorithm

```
solarScore = (uvIndex / 11 × 40) + ((100 − cloudCover) / 100 × 35) + (sunshineHours / 16 × 25)
```

| Component | Weight | Rationale |
|-----------|--------|-----------|
| UV intensity | 40% | Primary driver of photovoltaic output |
| Clear sky fraction | 35% | Direct vs diffuse irradiance ratio |
| Effective daylight hours | 25% | Total energy window, cloud-corrected |

Score is clamped 0–100 and mapped to Excellent / High / Moderate / Low bands.
Implemented as a computed property in `SolarLocation.kt`. Covered by 7 unit
tests in `SolarLocationTest`.

---

## 5. Libraries

| Concern | Library | Version |
|---------|---------|---------|
| Language | Kotlin | 2.0.20 |
| UI | Jetpack Compose + Material 3 | BOM 2024.09.00 |
| Navigation | Navigation Compose | 2.8.0 |
| Type-safe routes | kotlinx.serialization | 1.7.1 |
| Dependency injection | Hilt | 2.52 |
| Networking | Retrofit 2 + OkHttp 4 | 2.11.0 / 4.12.0 |
| JSON parsing | Moshi + KSP codegen | 1.15.1 |
| Local database | Room | 2.6.1 |
| Preferences | DataStore Preferences | 1.1.1 |
| Async | Coroutines + Flow | 1.8.1 |
| Pagination | Paging 3 (runtime + Compose) | 3.3.2 |
| Image loading | Coil | 2.7.0 |
| Build tooling | KSP | 2.0.20-1.0.25 |
| Testing | JUnit 4, MockK, Turbine | — |

---

## 6. AI Utilization Guide

### 6.1 Scope of Usage

| Area | AI involvement | Reality check |
|------|---------------|---------------|
| Gradle module scaffolding | High — build files, manifests, version catalog for all 7 modules generated from a dependency description | Saved ~2 hours of boilerplate |
| Open-Meteo DTOs | High — Moshi `@JsonClass` / `@Json` data classes generated from API documentation | Verified against live API responses |
| Hilt modules | High — `@Provides` / `@Binds` / `@Qualifier` patterns for two Retrofit instances | Required fix: `@Retention` missing on qualifier annotation |
| `SolarRepositoryImpl` | Medium — stale-while-revalidate caching + offline seed strategy were collaborative | I designed the strategy; AI wrote the implementation |
| Paging 3 pipeline | Medium — `CitySearchPagingSource` drafted by AI | **Critical bug found:** AI used `PagingData.from()` with `cachedIn()` — incompatible, causes runtime crash. Redesigned to dual-flow (browse = plain list, search = real Pager) |
| Duplicate key crash | Low — AI identified that name+country IDs are not unique | Fixed by switching to `geo_${city.id}` from the geocoding API's own integer |
| Type-safe navigation | Medium — `@Serializable` route classes and `toRoute<T>()` API drafted by AI | Verified against Navigation 2.8.0 changelog |
| Compose screens | Medium — initial composable skeletons generated | I restructured state hoisting, fixed inset double-counting, added spinner feedback |
| Solar score algorithm | Low — formula is a domain decision; AI verified the arithmetic | Weights chosen by me based on PV physics |
| Unit tests | Medium — MockK + Turbine boilerplate generated | I wrote the assertions |

### 6.2 Prompt Examples

**Prompt 1 — Paging 3 browse/search split**

> *"I have an Android Compose app with two list modes: browse (empty search, show
> Room cache) and search (user typing, call Open-Meteo geocoding API with Paging
> 3). My first attempt used `PagingData.from(list).cachedIn(viewModelScope)` for
> browse mode inside a `flatMapLatest`, but the app crashes when switching modes.
> Diagnose the issue and give me the correct architecture."*

AI correctly identified that `PagingData.from()` is not compatible with
`cachedIn()` — the operator expects PagingData produced by a real `Pager`. The
fix was a dual-flow ViewModel: a plain `Flow<List<SolarLocation>>` for browse
(no caching needed), and a genuine `Pager.flow.cachedIn(viewModelScope)` for
search. `HomeScreen` renders one or the other based on `state.query.isBlank()`.
The crash was eliminated.

**Prompt 2 — Temperature unit propagation**

> "In my Kotlin Compose app, temperature is always displayed as Celsius even though I have a `TemperatureUnit` preference stored in DataStore. The preference is never read at display time. I have: `LocationRow` composable (in `core:ui`) that hardcodes `°C`, `HomeViewModel` that holds `UserPreferencesRepository`, `HomeUiState` with no temperature unit field, and `DetailViewModel` that doesn't inject preferences at all. Give me the minimal set of changes to make all temperature displays across Home, Detail, and Favorites screens respect the stored preference."

AI produced the exact fix I implemented: (1) a `formatTemp(celsius, unit)` utility in `core:ui`, (2) `temperatureUnit: TemperatureUnit` added to `HomeUiState`, `DetailUiState`, and a new `FavoritesUiState`, (3) `LocationRow` updated to accept `temperatureUnit` defaulting to `CELSIUS` for backward compatibility, (4) each ViewModel reading from `preferences.preferences` flow and including the unit in its state. This meant zero changes to the domain or data layers.


### 6.3 Verification Process

For every AI-generated block, I applied these checks before accepting:

1. **Compile and run** — does it build clean? Does the screen render without
   crashing?
2. **Data flow trace** — manually walk: user action → ViewModel state update →
   use case / repository → DAO / API → StateFlow emit → recompose. Catches
   wrong dispatchers, missing `flowOn`, and unnecessary re-emissions.
3. **Edge cases** — empty list, no search results, offline mid-search, rotation
   during page load, rapid query typing. These are where AI-generated code
   consistently has gaps.
4. **Library version compatibility** — checked Paging 3 docs for `cachedIn`
   contract, Navigation 2.8.0 for `toRoute<T>()`, Compose BOM for
   `SingleChoiceSegmentedButtonRow` availability.

I did **not** trust AI for: the solar score weights (domain decision), the
30-minute cache TTL (based on Open-Meteo's update cadence), the
`NetworkMonitor` `callbackFlow` lifecycle (incorrect unregistration = memory
leak), the window insets fix (inner Scaffold double-counting nav bar insets —
a Compose-specific edge case AI got wrong), and whether `PagingData.from()`
works with `cachedIn` (it doesn't — AI misapplied this and I had to redesign).

### 6.4 Reflection

AI made the boilerplate-heavy parts of multi-module Android development
significantly faster. Seven `build.gradle.kts` files, five Hilt modules, ten
DTOs, and the Room schema would have taken the better part of a day to write
carefully. With AI drafting them, that time moved to reviewing and verifying —
which is where bugs hide.

The architectural decisions that matter were all made explicitly rather than
delegated: which layer owns `Resource<T>` (domain, not utilities), whether to
keep `:domain` separate from `:core` (merged — the pure-JVM benefit doesn't
justify a separate module at this scale), how to debounce without delaying
unrelated state changes (separate `_query` StateFlow, not the full UiState),
and how to propagate temperature units without changing the domain model (a
`formatTemp()` utility at the UI layer, flowing through every ViewModel's
UiState).

The pattern that emerged: AI drafts the mechanical shape of code; I make every
decision about where things live and why.

---
