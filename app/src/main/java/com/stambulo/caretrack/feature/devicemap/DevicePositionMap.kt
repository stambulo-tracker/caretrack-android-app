@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.devicemap

import android.annotation.SuppressLint
import android.content.ComponentCallbacks
import android.content.res.Configuration
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.stambulo.caretrack.BuildConfig
import com.stambulo.caretrack.R
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.designtokens.CareTrackTokens
import kotlinx.coroutines.delay

private enum class MapLoading { Loading, Ready, Failed }

@Composable
internal fun DevicePositionMap(
    point: DeviceLocation,
    modifier: Modifier = Modifier,
    styleUri: String = BuildConfig.MAP_STYLE_URL,
    positionKind: MapPositionKind = MapPositionKind.Current,
) {
    var attempt by remember { mutableIntStateOf(0) }
    var savedCamera by rememberSaveable { mutableStateOf<DoubleArray?>(null) }
    key(attempt) {
        var loading by remember { mutableStateOf(MapLoading.Loading) }
        val context = LocalContext.current
        val markerColor =
            if (positionKind == MapPositionKind.Current) {
                CareTrackTokens.colors.positive.toArgb()
            } else {
                CareTrackTokens.colors.negative.toArgb()
            }
        val markerOutline = CareTrackTokens.colors.surface.toArgb()
        val controller =
            remember {
                DeviceMapController(
                    context,
                    point,
                    styleUri,
                    markerColor,
                    markerOutline,
                    savedCamera,
                    onCameraChanged = { savedCamera = it },
                    onLoaded = { loading = MapLoading.Ready },
                    onError = { loading = MapLoading.Failed },
                )
            }
        MapLifecycle(controller)
        LaunchedEffect(controller) {
            delay(MAP_LOAD_TIMEOUT_MS)
            if (loading == MapLoading.Loading) loading = MapLoading.Failed
        }
        Box(modifier = modifier) {
            AndroidView(
                factory = { controller.view.apply { keepMapGesturesInsideView() } },
                modifier = Modifier.fillMaxSize().testTag("device-map-native"),
                update = {
                    controller.updatePoint(point)
                    controller.updateMarkerColor(markerColor)
                },
            )
            MapLoadingOverlay(loading, onRetry = { attempt++ }, Modifier.align(Alignment.Center))
            if (loading == MapLoading.Ready) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(CareTrackTokens.spacing.small),
                    shape = RoundedCornerShape(CareTrackTokens.radii.medium),
                    color = CareTrackTokens.colors.surface,
                ) {
                    Column {
                        TextButton(onClick = controller::zoomIn) { Text("+") }
                        TextButton(onClick = controller::zoomOut) { Text("−") }
                        TextButton(onClick = controller::centerOnPoint) { Text(stringResource(R.string.map_center)) }
                    }
                }
            }
        }
    }
}

// The MapView handles clicks and gestures itself; the listener only coordinates parent interception.
@SuppressLint("ClickableViewAccessibility")
private fun View.keepMapGesturesInsideView() {
    setOnTouchListener { view, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> view.parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.parent?.requestDisallowInterceptTouchEvent(false)
        }
        false
    }
}

@Composable
private fun MapLifecycle(controller: DeviceMapController) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    DisposableEffect(controller, lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> controller.start()
                    Lifecycle.Event.ON_RESUME -> controller.resume()
                    Lifecycle.Event.ON_PAUSE -> controller.pause()
                    Lifecycle.Event.ON_STOP -> controller.stop()
                    Lifecycle.Event.ON_DESTROY -> controller.destroy()
                    else -> Unit
                }
            }
        val callbacks =
            object : ComponentCallbacks {
                override fun onConfigurationChanged(newConfig: Configuration) = Unit

                override fun onLowMemory() = controller.lowMemory()
            }
        context.registerComponentCallbacks(callbacks)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            context.unregisterComponentCallbacks(callbacks)
            controller.destroy()
        }
    }
}

@Composable
private fun MapLoadingOverlay(
    loading: MapLoading,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    if (loading == MapLoading.Ready) return
    Surface(modifier = modifier, shape = RoundedCornerShape(CareTrackTokens.radii.medium)) {
        Column(
            modifier = Modifier.padding(CareTrackTokens.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (loading) {
                MapLoading.Loading -> {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.map_loading))
                }
                MapLoading.Failed -> {
                    Text(stringResource(R.string.map_error))
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
                MapLoading.Ready -> Unit
            }
        }
    }
}

private const val MAP_LOAD_TIMEOUT_MS = 20_000L
