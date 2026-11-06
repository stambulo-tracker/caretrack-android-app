package com.stambulo.caretrack

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState
import com.stambulo.caretrack.feature.trackerlist.DevicesRoute
import com.stambulo.caretrack.feature.trackerlist.DevicesUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import com.stambulo.caretrack.uilib.theme.CareTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DeviceMapNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun mapUsesSelectedDeviceUpdatesPointAndReturnsToDetails() {
        val point = DeviceLocation(47.01, 28.86, 12f, 1_000)
        val location = mutableStateOf(DeviceLocationState("phone", point, false, evaluatedAtMillis = 2_000))
        val observed = mutableListOf<String?>()
        compose.setContent {
            CareTrackTheme {
                DevicesRoute(
                    state = DevicesUiState.Content(listOf(device())),
                    onRetry = {},
                    locationState = location.value,
                    onObservedDeviceChange = { observed += it },
                    mapContent = { value, modifier -> Text("marker:${value.latitude},${value.longitude}", modifier) },
                )
            }
        }
        compose.onNodeWithText("Phone").performClick()
        compose.onNodeWithText("Карта", useUnmergedTree = true).performClick()
        compose.onNodeWithText("marker:47.01,28.86").assertIsDisplayed()
        repeat(2) {
            compose.onNodeWithText("История").performClick()
            compose.onNodeWithText("marker:47.01,28.86").assertIsDisplayed()
        }
        compose.runOnIdle {
            assertEquals("phone", observed.last())
            location.value = location.value.copy(point = point.copy(latitude = 47.02))
        }
        compose.onNodeWithText("marker:47.02,28.86").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("marker:47.02,28.86").assertDoesNotExist()
        compose.onNodeWithContentDescription("Назад").performScrollTo().performClick()
        compose.onNodeWithText("Ваши устройства").assertIsDisplayed()
    }

    @Test fun noCoordinatesDoesNotShowFakeMarkerAndCanRetry() {
        var mapCalls = 0
        var retries = 0
        compose.setContent {
            CareTrackTheme {
                DevicesRoute(
                    state = DevicesUiState.Content(listOf(device())),
                    onRetry = {},
                    locationState = DeviceLocationState("phone", isLoading = false, hasError = true),
                    onLocationRetry = { retries++ },
                    mapContent = { _, _ -> mapCalls++ },
                )
            }
        }
        compose.onNodeWithText("Phone").performClick()
        compose.onNodeWithText("Карта", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Карта появится, когда Tracker передаст координаты").assertIsDisplayed()
        compose.onNodeWithText("Повторить").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(0, mapCalls)
            assertEquals(1, retries)
        }
    }

    private fun device() =
        TrackerListItemUiModel(
            deviceId = "phone",
            name = "Phone",
            connectionState = TrackerConnectionUiState.Online,
            connectionLabel = "Онлайн",
            lastSeenLabel = "Только что",
            batteryLabel = "78%",
            trackingModeLabel = "PRECISE",
        )
}
