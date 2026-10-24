# Selected device map

Open the map from the location card, the device's Map tab or the Open map quick action. Back returns to details; the system Back button does the same. Device observation and location polling remain attached to the selected device across this navigation.

The native renderer is MapLibre Android OpenGL 13.7.1. OpenFreeMap's Liberty style is the default online basemap. The position is a local GeoJSON source drawn as one blue marker; no observer location permission or user-location component is used. Accuracy and timestamp are shown in the existing location panel. The marker is not an accuracy-radius circle.

New points update the marker without resetting a manually selected camera. Use “К позиции” to center on the latest point. Camera target and zoom survive configuration/state restoration while the map is open. MapView lifecycle and memory callbacks are forwarded and the renderer is destroyed on leaving the map.

Loading, map-style failures, location errors, empty positions and stale points are distinct. A missing point never creates a marker at zero coordinates. Actual zero coordinates remain valid. Polar positions outside Web Mercator's latitude range retain their coordinates in the panel but do not initialize the basemap.

## Provider configuration

Override the default style at build time with the Gradle property `caretrack.mapStyleUrl`. No API key is required by the default provider. If changing the provider, review its service terms and attribution requirements; update the provider label as appropriate. MapLibre's built-in attribution remains enabled, and OpenStreetMap/OpenFreeMap credit links are visible below the map.

- [MapLibre Android](https://maplibre.org/maplibre-native/android/examples/getting-started/)
- [OpenFreeMap mobile style guidance](https://openfreemap.org/quick_start/)

The public basemap needs network access and is an external service. This change does not implement offline downloads, routing or location history. Production availability and sustained usage should be reviewed before broader rollout.

## Verification

The debug-only `map-test-style.json` fixture verifies native rendering without downloading tiles. The `NativeDeviceMapTest` instrumentation test accepts an optional `mapSmokeStyle` argument for an explicit live-provider smoke check. Navigation tests inject a deterministic map body to verify selected-device isolation, point updates, retries and back navigation independently of network/GPU timing.
