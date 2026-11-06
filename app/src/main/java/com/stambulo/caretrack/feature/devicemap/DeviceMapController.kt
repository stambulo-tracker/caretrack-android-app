package com.stambulo.caretrack.feature.devicemap

import android.content.Context
import com.stambulo.caretrack.data.repository.DeviceLocation
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource

@Suppress("TooManyFunctions")
internal class DeviceMapController(
    context: Context,
    initialPoint: DeviceLocation,
    styleUri: String,
    markerColor: Int,
    markerOutline: Int,
    savedCamera: DoubleArray?,
    onCameraChanged: (DoubleArray) -> Unit,
    onLoaded: () -> Unit,
    onError: () -> Unit,
) {
    val view: MapView
    private var map: MapLibreMap? = null
    private var point = initialPoint
    private var source: GeoJsonSource? = null
    private var pointLayer: CircleLayer? = null
    private var currentMarkerColor = markerColor
    private var started = false
    private var resumed = false
    private var destroyed = false

    init {
        MapLibre.getInstance(context.applicationContext)
        view = MapView(context)
        view.onCreate(null)
        view.addOnDidFailLoadingMapListener { if (!destroyed) onError() }
        view.getMapAsync { nativeMap ->
            if (!destroyed) {
                map = nativeMap
                nativeMap.addOnCameraIdleListener {
                    if (!destroyed) {
                        val camera = nativeMap.cameraPosition
                        camera.target?.let { onCameraChanged(doubleArrayOf(it.latitude, it.longitude, camera.zoom)) }
                    }
                }
                nativeMap.setStyle(styleUri) { style ->
                    if (!destroyed) {
                        val locationSource = GeoJsonSource(POINT_SOURCE, point.mapPointGeoJson())
                        source = locationSource
                        style.addSource(locationSource)
                        val layer =
                            CircleLayer(POINT_LAYER, POINT_SOURCE).withProperties(
                                circleRadius(MARKER_RADIUS),
                                circleColor(currentMarkerColor),
                                circleStrokeWidth(MARKER_OUTLINE),
                                circleStrokeColor(markerOutline),
                            )
                        pointLayer = layer
                        style.addLayer(layer)
                        val pointTarget = LatLng(point.latitude, point.longitude)
                        val target = savedCamera?.let { LatLng(it[0], it[1]) } ?: pointTarget
                        nativeMap.cameraPosition =
                            CameraPosition
                                .Builder()
                                .target(target)
                                .zoom(savedCamera?.get(2) ?: INITIAL_ZOOM)
                                .build()
                        onLoaded()
                    }
                }
            }
        }
    }

    fun updatePoint(value: DeviceLocation) {
        if (destroyed || point == value) return
        point = value
        source?.setGeoJson(value.mapPointGeoJson())
    }

    fun updateMarkerColor(value: Int) {
        if (destroyed || value == currentMarkerColor) return
        currentMarkerColor = value
        pointLayer?.setProperties(circleColor(value))
    }

    fun centerOnPoint() {
        if (!destroyed) map?.animateCamera(CameraUpdateFactory.newLatLng(LatLng(point.latitude, point.longitude)))
    }

    fun zoomIn() {
        if (!destroyed) map?.animateCamera(CameraUpdateFactory.zoomIn())
    }

    fun zoomOut() {
        if (!destroyed) map?.animateCamera(CameraUpdateFactory.zoomOut())
    }

    fun start() {
        if (!started && !destroyed) {
            view.onStart()
            started = true
        }
    }

    fun resume() {
        if (!resumed && !destroyed) {
            view.onResume()
            resumed = true
        }
    }

    fun pause() {
        if (resumed && !destroyed) {
            view.onPause()
            resumed = false
        }
    }

    fun stop() {
        if (started && !destroyed) {
            view.onStop()
            started = false
        }
    }

    fun lowMemory() {
        if (!destroyed) view.onLowMemory()
    }

    fun destroy() {
        if (destroyed) return
        pause()
        stop()
        destroyed = true
        source = null
        pointLayer = null
        map = null
        view.onDestroy()
    }
}

internal fun DeviceLocation.mapPointGeoJson(): String =
    buildJsonObject {
        put("type", "Feature")
        putJsonObject("properties") { }
        putJsonObject("geometry") {
            put("type", "Point")
            putJsonArray("coordinates") {
                add(longitude)
                add(latitude)
            }
        }
    }.toString()

private const val POINT_SOURCE = "selected-device-position"
private const val POINT_LAYER = "selected-device-marker"
private const val INITIAL_ZOOM = 15.0
private const val MARKER_RADIUS = 8f
private const val MARKER_OUTLINE = 3f
