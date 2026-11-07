package com.stambulo.caretrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import com.stambulo.caretrack.data.network.KtorTrackerApi
import com.stambulo.caretrack.data.network.createCareTrackHttpClient
import com.stambulo.caretrack.data.repository.DefaultTrackerRepository
import com.stambulo.caretrack.feature.trackerlist.DevicesRoute
import com.stambulo.caretrack.feature.trackerlist.DevicesViewModel
import com.stambulo.caretrack.uilib.theme.CareTrackTheme

class MainActivity : ComponentActivity() {
    private val httpClient by lazy(::createCareTrackHttpClient)
    private val devicesViewModel: DevicesViewModel by viewModels {
        DevicesViewModel.factory(
            DefaultTrackerRepository(KtorTrackerApi(httpClient)),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CareTrackTheme {
                val state = devicesViewModel.uiState.collectAsState().value
                DevicesRoute(
                    state = state,
                    onRetry = devicesViewModel::retry,
                    onRefresh = devicesViewModel::refresh,
                    modeCommands = devicesViewModel.modeCommands.collectAsState().value,
                    onTrackingModeChange = devicesViewModel::changeTrackingMode,
                    onObservedDeviceChange = devicesViewModel::observeDevice,
                    locationState = devicesViewModel.locationState.collectAsState().value,
                    onLocationRetry = devicesViewModel::retryLocation,
                    deleting = devicesViewModel.deleting.collectAsState().value,
                    deleteError = devicesViewModel.deleteError.collectAsState().value,
                    deletedDevice = devicesViewModel.deletedDevice.collectAsState().value,
                    onDelete = devicesViewModel::deleteTracker,
                    onClearDeleteError = devicesViewModel::clearDeleteError,
                    onClearDeletedDevice = devicesViewModel::clearDeletedDevice,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        devicesViewModel.onStart()
    }

    override fun onStop() {
        devicesViewModel.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) {
            httpClient.close()
        }
        super.onDestroy()
    }
}
