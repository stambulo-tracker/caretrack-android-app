# CareTrack — Android Observer

CareTrack is the Android observer application in the Tracker Ecosystem, a personal location-tracking system. It connects to Tracker Server API v2 to display registered devices, their last known positions and coordinate history.

**Project status:** development prototype for controlled testing. The v2 client is implemented; full end-to-end verification, authentication and device-level access control remain planned work. Do not expose the unauthenticated backend or use real personal location records in a public demonstration.

## Features

- Device list with server-reported online/offline status, last contact time and battery level.
- Automatic foreground polling, manual refresh and separate backend-availability feedback; previously loaded data remains visible in memory after a failed refresh.
- Scrollable device details with an embedded square (1:1) MapLibre map, coordinate timestamp, accuracy and last-known position indicators.
- Selected-device location polling, explicit loading/error/empty states, and device history with cursor-based pagination.
- Device renaming and confirmed deletion of offline devices. Online devices cannot be deleted through the current Observer UI.
- Reusable Compose UI components, centralized design tokens, light and dark themes, and synthetic-data previews.

Tracker v2 no longer supports remote tracking-mode commands or observer leases. CareTrack does not implement those features in this revision.

## System context

| Component | Responsibility |
| --- | --- |
| Tracker Android | Captures location and device state, persists measurements locally and synchronizes them with the server. |
| Tracker Server | Validates and stores location batches and exposes device status and location history through API v2. |
| CareTrack (this repository) | Observes devices, displays their status and last known position, retrieves paginated history, and supports device renaming and deletion. |

```mermaid
flowchart LR
    T[Tracker Android] -->|Location batches and device state| S[Tracker Server v2]
    S -->|Acknowledgements and rejections| T
    C[CareTrack Android] -->|Device and history queries| S
    S -->|Device status and stored locations| C
    C -->|Rename and delete requests| S
```

## Architecture

The app uses a layered, MVVM-style architecture with reactive UI state and explicit repository and network interfaces. Dependencies are assembled in `MainActivity`; no dependency-injection framework is required. The v2 adapter preserves the existing repository contract while isolating the new wire models.

```mermaid
flowchart TD
    UI[Jetpack Compose screens] --> VM[DevicesViewModel]
    VM --> R[TrackerRepository interface]
    R --> DR[DefaultTrackerRepository]
    DR --> A[TrackerApi contract]
    A --> AD[TrackerApiV2Adapter]
    AD --> K[KtorTrackerApiV2]
    K --> API[Tracker Server API v2]
    VM -. StateFlow UI state .-> UI
    UI --> M[Embedded MapLibre MapView]
    UI --> U[ui-lib]
    U --> D[design-tokens]
```

- **Presentation:** Compose screens and `DevicesViewModel` expose device-list, selected-location and history state through `StateFlow`.
- **Data:** `DefaultTrackerRepository` maps network results into application models. `TrackerApiV2Adapter` converts v2 timestamps from ISO 8601 to epoch milliseconds and maps paginated responses into the existing repository contract.
- **Networking:** `KtorTrackerApiV2` uses Ktor Client with the OkHttp engine and Kotlinx Serialization, with typed HTTP, network, timeout and invalid-response errors.
- **Concurrency:** coroutine jobs poll the device list and latest location of the selected device, with cancellation on stop; manual refresh and automatic list refresh are coordinated.
- **Map:** `EmbeddedDeviceMap` hosts the square map, while `DeviceMapController` manages the native renderer, GeoJSON marker and camera. See [map documentation](docs/device-map.md) for details.

### Gradle modules

| Module | Responsibility |
| --- | --- |
| `:app` | Application entry point, screens, ViewModel, data and map integration. |
| `:ui-lib` | Reusable Compose components and application theme. |
| `:design-tokens` | Shared colors, typography, spacing and dimensions. |

## API v2 integration

| Method and path | Usage |
| --- | --- |
| `GET /health` | Backend health check supported by the client. |
| `GET /api/v2/trackers` | Device list; the current refresh flow checks this data endpoint to determine availability. |
| `GET /api/v2/trackers/{deviceId}/locations` | Latest point (`limit=1`) or location history (`limit=100` and optional cursor). |
| `PATCH /api/v2/trackers/{deviceId}` | Rename a device. |
| `DELETE /api/v2/trackers/{deviceId}` | Delete an offline device through the current UI after confirmation. |

The server reports device connectivity independently of the actual time a location was measured. CareTrack does not apply the former local 30-day visibility filter. Automatic list and selected-location polling currently use a 12-second delay between requests while active, rather than a guaranteed fixed delivery interval.

The current UI classifies a point as fresh only if the reported device is online and the measurement is no more than 25 minutes old and not in the future. Other valid points are shown as last-known positions; a backend failure does not automatically change a previously reported device status to offline.

## Technology stack

| Area | Technology |
| --- | --- |
| Android | Kotlin, Android SDK 29+ (minSdk), Jetpack Compose, Material 3 |
| State and concurrency | AndroidX ViewModel, Kotlin Coroutines, StateFlow |
| Networking | Ktor Client (OkHttp), Kotlinx Serialization |
| Maps | MapLibre Android OpenGL, GeoJSON, OpenFreeMap default basemap |
| Testing | JUnit 4, kotlinx-coroutines-test, Ktor MockEngine, Compose UI testing, Espresso |
| Build and quality | Gradle Kotlin DSL, version catalog, ktlint, Detekt, Android Lint, GitHub Actions |

Exact dependency versions are maintained in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Build and verification

### Prerequisites

- Android Studio with support for the project's Android Gradle Plugin and SDK configuration.
- Android SDK platform 37 (compileSdk and targetSdk); an emulator or device running Android 10 (API 29) or later.
- JDK 21 to bootstrap Gradle, as in CI. The checked-in Gradle daemon JVM criteria request JDK 25 and configure toolchain resolution.
- Internet access for dependency resolution; the default map style also uses an external service.

Clone the repository, open its root directory in Android Studio and allow Gradle sync to complete. Use the checked-in Gradle wrapper.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

### Configure an isolated test backend

Override the backend base URL with the Gradle property `caretrack.trackerApiV2BaseUrl`. It must point to the root of your own isolated Tracker Server v2 instance, without `/api/v2` or `/health` appended; the client adds those paths.

```bash
./gradlew assembleDebug -Pcaretrack.trackerApiV2BaseUrl=https://your-private-test-host.example/
```

Replace the example hostname with a reachable test instance. The same build property may be set in your local Gradle configuration for Android Studio Run or `installDebug`. Verify network isolation and use synthetic device and location data; do not rely on the checked-in default deployment configuration for independent demonstrations.

The optional Gradle property `caretrack.mapStyleUrl` overrides the map style. See [map provider configuration](docs/device-map.md#provider-configuration).

## Testing and continuous integration

The repository includes unit and instrumentation tests covering:

- API v2 request construction, response validation, adapter timestamp parsing and pagination using synthetic Ktor MockEngine responses.
- Repository behavior, device list loading, polling, status and selected-device location polling.
- Location freshness, marker geometry and selected-device map state.
- Compose navigation, embedded map dimensions, detail/scroll behavior, and native map rendering.

Run the same quality checks, local unit tests and debug build configured in [Android CI](.github/workflows/android-ci.yml):

```bash
./gradlew --no-daemon ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug
```

Run device-based instrumentation tests separately with a connected emulator or device:

```bash
./gradlew connectedDebugAndroidTest
```

A debug-only map-style fixture supports deterministic native-map testing. The current GitHub Actions workflow does not execute instrumentation tests. Passing component-level tests does not establish end-to-end system reliability or validate native gesture behavior on physical devices.

## Limitations and planned improvements

- Authentication and device-level authorization across the tracking system; the current backend is intended only for a protected private test environment.
- Persistent Room-backed Observer cache and offline history; currently loaded device, location and history state lives in memory.
- Further refinement of freshness policy, device visibility controls, polling intervals and history presentation.
- End-to-end integration verification, physical-device map/gesture testing and broader automated integration coverage.
- A reproducible isolated demo environment and updated, sanitized screenshots and demonstration material.

## About

Personal engineering project by Anatolie Stambulo, focused on Android development, reactive state management, geolocation visualization, modular UI and automated testing.

No open-source license is currently specified in this repository.
