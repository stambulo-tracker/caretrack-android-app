# CareTrack — Android Observer

CareTrack is the Android observer application in a personal location-tracking system. It presents the status and last known position of registered tracking devices, provides a selected-device map, and lets an observer request changes to a device's tracking mode.

**Project status:** development prototype for controlled testing. The current backend integration is not intended for public access or real personal location data without additional security controls.

## Features

- Device list with connection status, last activity, battery level and tracking mode.
- Automatic polling, manual refresh and separate backend-availability feedback.
- Selected-device details and last known location on a native MapLibre map, including coordinate accuracy and timestamp.
- Fresh and stale location indicators, with explicit handling of disconnected devices and missing coordinates.
- Tracking-mode requests with pending, success and failure states.
- Device observation and location polling tied to the selected device.
- Reusable Compose UI components and centralized design tokens.

Location-history browsing is not implemented in this revision.

## System context

| Component | Responsibility |
| --- | --- |
| Tracker Android | Captures location and device state and sends them to the server. |
| Tracker Server | Receives and stores tracking data and exposes a device API. |
| CareTrack (this repository) | Observes devices, displays their status and last known position, and requests tracking-mode changes. |

```mermaid
flowchart LR
    T[Tracker Android] -->|Location and device state| S[Tracker Server]
    C[CareTrack Android] -->|Device queries and mode requests| S
    S -->|Device status and location| C
```

The diagram describes the intended system roles. The current CareTrack client uses the earlier API contract; compatibility with Tracker Server v2 requires integration work and verification.

## Architecture

The application uses a layered, MVVM-style architecture with reactive UI state and explicit repository and network interfaces. Dependencies are assembled in `MainActivity`; no dependency-injection framework is required.

```mermaid
flowchart TD
    UI[Jetpack Compose screens] --> VM[DevicesViewModel]
    VM --> R[TrackerRepository interface]
    R --> DR[DefaultTrackerRepository]
    DR --> A[TrackerApi interface]
    A --> K[KtorTrackerApi]
    K --> API[Backend API]
    VM -. StateFlow UI state .-> UI
    UI --> M[MapLibre MapView / DeviceMapController]
    UI --> U[ui-lib]
    U --> D[design-tokens]
```

- **Presentation:** Compose screens, UI models, and a `ViewModel` exposing `StateFlow` for device, location and command state.
- **Data:** `TrackerRepository` abstracts network operations and maps network DTOs to application models. `KtorTrackerApi` uses a Ktor HTTP client with Kotlinx Serialization.
- **Map:** `DeviceMapController` manages the native MapLibre renderer, GeoJSON position marker and camera. Map lifecycle and memory callbacks are forwarded to the renderer.
- **Concurrency:** Kotlin coroutines handle device polling, selected-device observation and tracking-mode request confirmation. The ViewModel uses cancellation and timeouts to manage asynchronous work.

### Gradle modules

| Module | Responsibility |
| --- | --- |
| `:app` | Application entry point, screens, ViewModel, data and map integration. |
| `:ui-lib` | Reusable Compose components and application theme. |
| `:design-tokens` | Shared colors, typography, spacing and dimensions. |

See [selected-device map documentation](docs/device-map.md) for map behavior, configuration, verification and device visibility rules.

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
- Android SDK platform 37 (compileSdk and targetSdk); an emulator or device running Android 10 (API 29) or later for installation.
- JDK 21 to bootstrap Gradle, as used in CI. The checked-in Gradle daemon JVM criteria request JDK 25 and configure toolchain resolution.
- Internet access for dependency resolution. The default map style also uses an external service.

Clone this repository, open the root directory in Android Studio and allow Gradle sync to complete. Use the checked-in Gradle wrapper.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

### Run safely

The current application has a built-in backend URL in `createCareTrackHttpClient` in `app/src/main/java/com/stambulo/caretrack/data/network/KtorTrackerApi.kt`. It does not yet expose a backend URL Gradle property. For an independent demonstration, configure that URL in a local working copy to point to an isolated, compatible test backend using synthetic device data. Do not use the existing deployment or real location records as a public demo. The app can then be installed using Android Studio's Run action or `./gradlew installDebug`.

The optional Gradle property `caretrack.mapStyleUrl` overrides the map style at build time. See [map provider configuration](docs/device-map.md#provider-configuration) for details.

## Testing and continuous integration

The repository includes unit and instrumentation tests covering:

- Device list loading, polling, sorting and visibility.
- Backend availability, errors and selected-device observation.
- Network requests, DTO parsing, repository behavior and tracking-mode commands.
- Device location freshness, marker geometry and selected-device map state.
- Compose navigation, tracking-mode UI and native map rendering.

Run the same quality checks, local unit tests and debug build configured in [Android CI](.github/workflows/android-ci.yml):

```bash
./gradlew --no-daemon ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug
```

Run device-based instrumentation tests separately with a connected emulator or device:

```bash
./gradlew connectedDebugAndroidTest
```

The instrumentation suite includes a debug-only map-style fixture for deterministic map rendering. Instrumentation tests are not part of the current GitHub Actions workflow.

## Limitations and planned improvements

- Authentication and access control for the complete tracking system.
- Externalized backend configuration and a reproducible, isolated demo environment.
- Migration and end-to-end verification against the Tracker Server v2 API.
- Location-history browsing.
- Sanitized screenshots and demonstration material; broader automated integration coverage.

## About

Personal engineering project by Anatolie Stambulo, focused on Android development, reactive state management, geolocation visualization, modular UI, and automated testing.

No open-source license is currently specified in this repository.
