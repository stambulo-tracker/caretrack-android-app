# Embedded device map

CareTrack displays the selected device's last known position inside Device Details, rather than navigating to a standalone map screen.

## Navigation and layout

- Both ONLINE and OFFLINE devices open the same Device Details destination.
- The native map is embedded in the overview card with a 1:1 aspect ratio. Details scroll vertically while bottom navigation remains fixed.
- Native map gestures are coordinated with parent scrolling; zoom, panning and the center-on-position action remain available.
- The History action opens a separate paginated coordinate list for the selected device; Back returns to details, then to the device list.
- Location polling is tied to the selected device and active foreground state. The Observer does not request the user's own location.

## Location and marker behavior

The native renderer is MapLibre Android OpenGL 13.7.1. OpenFreeMap's Liberty style is the default online basemap. A local GeoJSON source represents a single measured position, not a route or accuracy-radius circle.

| Condition | Marker behavior |
| --- | --- |
| Device ONLINE; location age from 0 to 25 minutes inclusive | Green current-position marker. |
| Device OFFLINE, location older than 25 minutes, or future timestamp | Red last-known-position marker. |
| No point available | No marker; show loading or no-position feedback. |
| Latitude outside the supported Web Mercator range | Retain coordinates in the location panel; do not initialize the basemap for that point. |

The freshness window describes the current client policy, not a guarantee that the device is physically online or that the displayed coordinates reflect its present location. The selected-device location endpoint returns the latest measured point. The time of server contact and measurement time are separate fields. Timestamp and accuracy are presented in the location panel.

Backend availability is reported independently of the device status. A failed refresh retains previously displayed device data in memory and indicates that the backend is unavailable. It does not prove that the device itself is offline.

New points update the marker without resetting the manually selected camera. Use the center-on-position control to return to the latest point. Camera target and zoom can survive saved-state restoration while the map is displayed. MapView lifecycle and memory callbacks are forwarded, and the renderer is destroyed when disposed.

Loading, style failures, location errors and missing positions have separate feedback. Missing coordinates never create a marker at zero coordinates; an actual point at zero coordinates is valid.

## Device visibility and history

CareTrack uses the server's current online flag and displayed device list. It no longer applies the old 30-day activity cutoff. The v2 backend applies its own location retention policy; it returns devices with retained locations.

History is now implemented as a separate list of measured coordinates, timestamps and optional accuracy. The repository requests pages of up to 100 points and passes the server's opaque `nextCursor` to load more. The current map displays one selected point, not the complete movement path. Offline map downloads, historical route rendering, and persistent Observer history caching are not implemented.

## Provider configuration

Override the default style at build time with the Gradle property `caretrack.mapStyleUrl`. No API key is required by the default provider. If changing the provider, review its service terms and attribution requirements and update the provider label as appropriate. MapLibre attribution and OpenStreetMap/OpenFreeMap credit links are visible below the map.

- [MapLibre Android](https://maplibre.org/maplibre-native/android/examples/getting-started/)
- [OpenFreeMap mobile style guidance](https://openfreemap.org/quick_start/)

The default basemap depends on an external online service. Review sustained usage and provider availability before broader rollout; use synthetic coordinates for public demonstrations.

## Verification

The debug-only `map-test-style.json` fixture supports native rendering verification without downloading tiles. `NativeDeviceMapTest` accepts an optional `mapSmokeStyle` argument for an explicit live-provider smoke check. Navigation tests can inject a deterministic map body to verify selected-device isolation, square dimensions, history navigation, back navigation and state changes independently of network/GPU timing.

```bash
./gradlew connectedDebugAndroidTest
```

Instrumentation testing requires a connected emulator or device and is not executed by the current Android CI workflow. Validate native zoom/pan gestures, parent scrolling, lifecycle behavior and map rendering on physical devices before claiming device-level verification.
