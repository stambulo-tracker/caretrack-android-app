# Selected device map

Online devices open Device Details. Open the map from the overview card or Map tab. CONNECTION_LOST and OFFLINE cards open their selected device directly on the map. Back returns to the screen that opened the map; recovery to ONLINE does not change this navigation origin. Device observation and location polling remain attached to the selected device.

The native renderer is MapLibre Android OpenGL 13.7.1. OpenFreeMap's Liberty style is the default online basemap. The position is a local GeoJSON source drawn as one marker: green only for an ONLINE device with a fresh point, red for disconnected devices or a non-fresh point. Future timestamps are never fresh. Marker color updates in place when status, point, or time changes; no observer location permission or user-location component is used. Accuracy and timestamp are shown in the existing location panel. The marker is not an accuracy-radius circle.

New points update the marker without resetting a manually selected camera. Use “К позиции” to center on the latest point. Camera target and zoom survive configuration/state restoration while the map is open. MapView lifecycle and memory callbacks are forwarded and the renderer is destroyed on leaving the map.

Loading, map-style failures, location errors, empty positions and stale points are distinct. A missing point never creates a marker at zero coordinates. Actual zero coordinates remain valid. Polar positions outside Web Mercator's latitude range retain their coordinates in the panel but do not initialize the basemap.

## Provider configuration

Override the default style at build time with the Gradle property `caretrack.mapStyleUrl`. No API key is required by the default provider. If changing the provider, review its service terms and attribution requirements; update the provider label as appropriate. MapLibre's built-in attribution remains enabled, and OpenStreetMap/OpenFreeMap credit links are visible below the map.

- [MapLibre Android](https://maplibre.org/maplibre-native/android/examples/getting-started/)
- [OpenFreeMap mobile style guidance](https://openfreemap.org/quick_start/)

The public basemap needs network access and is an external service. This change does not implement offline downloads, routing or location history. Production availability and sustained usage should be reviewed before broader rollout.

## Verification

The debug-only `map-test-style.json` fixture verifies native rendering without downloading tiles. The `NativeDeviceMapTest` instrumentation test accepts an optional `mapSmokeStyle` argument for an explicit live-provider smoke check. Navigation tests inject a deterministic map body to verify selected-device isolation, point updates, retries and back navigation independently of network/GPU timing.

## Device visibility

All statuses use the same inclusive 30 x 24 hour cutoff based on lastSeenAt (server receipt time of the Tracker heartbeat). Missing or non-positive activity timestamps are excluded. Server heartbeat timestamps ahead of the Observer clock remain visible: clock skew must not hide active devices. This differs from coordinate timestamps, where future points are never considered fresh. lastObservedAt records Observer viewing and does not extend visibility. Initial load, polling, recovery and pull-to-refresh share the filter. Counts use the displayed list. Backend availability is separate from the reported Tracker status.

Red positions retain the actual point timestamp and accuracy, with a last-known-position warning and an additional disconnected notice when applicable. No coordinates means no marker. History continues to show the Android Toast: Функция не реализована.
