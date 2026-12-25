package com.stambulo.caretrack

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.feature.devicemap.MapPositionKind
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

    @Test fun embeddedMapUsesSelectedDeviceUpdatesPointAndReturnsFromHistory() {
        val point = DeviceLocation(47.01, 28.86, 12f, 1_000)
        val location = mutableStateOf(DeviceLocationState("phone", point, false, evaluatedAtMillis = 2_000))
        val observed = mutableListOf<String?>()
        val historyRequests = mutableListOf<String>()
        compose.setContent {
            CareTrackTheme {
                DevicesRoute(
                    state = DevicesUiState.Content(listOf(device())),
                    onRetry = {},
                    locationState = location.value,
                    onObservedDeviceChange = { observed += it },
                    onLoadHistory = { id, _ -> historyRequests += id },
                    mapContent = { value, _, modifier -> Text("marker:${value.latitude},${value.longitude}", modifier) },
                )
            }
        }
        compose.onNodeWithText("Phone").performClick()
        compose.onNodeWithText("marker:47.01,28.86").assertIsDisplayed()
        compose.onNodeWithText("Открыть на карте").assertDoesNotExist()
        compose.onNodeWithText("Карта", useUnmergedTree = true).assertDoesNotExist()
        val mapSize = compose.onNodeWithTag("device-map-square").fetchSemanticsNode().size
        assertEquals(mapSize.width, mapSize.height)
        compose.onNodeWithText("Последняя геопозиция").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("История").performClick()
        compose.onNodeWithText("История координат").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("phone"), historyRequests) }
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("marker:47.01,28.86").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals("phone", observed.last())
            location.value = location.value.copy(point = point.copy(latitude = 47.02))
        }
        compose.onNodeWithText("marker:47.02,28.86").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("marker:47.02,28.86").assertDoesNotExist()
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
                    mapContent = { _, _, _ -> mapCalls++ },
                )
            }
        }
        compose.onNodeWithText("Phone").performClick()
        compose.onNodeWithText("Нет данных о местоположении").assertIsDisplayed()
        compose.onNodeWithText("Повторить").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(0, mapCalls)
            assertEquals(1, retries)
        }
    }

    @Test fun disconnectedDeviceOpensDetailsWithMapAndRecoversWithoutReopening() {
        val point = DeviceLocation(47.01, 28.86, 12f, System.currentTimeMillis())
        val tracker = device().copy(connectionState = TrackerConnectionUiState.Offline, connectionLabel = "Офлайн")
        val state =
            mutableStateOf<DevicesUiState>(DevicesUiState.Content(listOf(device().copy(deviceId = "other", name = "Other"), tracker)))
        val location = mutableStateOf(DeviceLocationState("phone", point, false))
        val observed = mutableListOf<String?>()
        compose.setContent {
            CareTrackTheme {
                DevicesRoute(
                    state = state.value,
                    onRetry = {},
                    locationState = location.value,
                    onObservedDeviceChange = { observed += it },
                    mapContent = { value, kind, modifier -> Text("$kind:${value.latitude}", modifier) },
                )
            }
        }
        compose.onNodeWithText("Phone").performClick()
        compose.onNodeWithText("${MapPositionKind.LastKnown}:47.01").assertIsDisplayed()
        compose.onNodeWithText("Частота обновлений").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals("phone", observed.last())
            state.value = DevicesUiState.Content(listOf(tracker.copy(connectionState = TrackerConnectionUiState.Online)))
        }
        compose.onNodeWithText("${MapPositionKind.Current}:47.01").assertIsDisplayed()
        compose.runOnIdle {
            location.value = location.value.copy(point = point.copy(timestamp = point.timestamp - 26 * 60_000L))
        }
        compose.onNodeWithText("${MapPositionKind.LastKnown}:47.01").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Ваши устройства").assertIsDisplayed()
    }

    @Test fun offlineDeviceWithoutCoordinatesShowsEmptyMapAndReturnsToList() {
        compose.setContent {
            CareTrackTheme {
                DevicesRoute(
                    state = DevicesUiState.Content(listOf(device().copy(connectionState = TrackerConnectionUiState.Offline))),
                    onRetry = {},
                    locationState = DeviceLocationState("phone", isLoading = false),
                    mapContent = { _, _, _ -> error("No marker expected") },
                )
            }
        }
        compose.onNodeWithText("Phone").performClick()
        compose.onNodeWithText("Нет данных о местоположении").assertIsDisplayed()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithText("Ваши устройства").assertIsDisplayed()
    }

    private fun device() =
        TrackerListItemUiModel(
            deviceId = "phone",
            name = "Phone",
            connectionState = TrackerConnectionUiState.Online,
            connectionLabel = "Онлайн",
            lastSeenLabel = "Только что",
            batteryLabel = "78%",
        )
}
