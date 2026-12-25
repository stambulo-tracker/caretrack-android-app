package com.stambulo.caretrack

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.feature.devicemap.DevicePositionMap
import com.stambulo.caretrack.feature.trackerdetails.DeviceDetailsScreen
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState
import com.stambulo.caretrack.feature.trackerlist.DevicesUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import com.stambulo.caretrack.uilib.theme.CareTrackTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

class NativeDeviceMapTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun nativeRendererLoadsLocalStyleAndSupportsCentering() {
        val style = InstrumentationRegistry.getArguments().getString("mapSmokeStyle") ?: "asset://map-test-style.json"
        val point = DeviceLocation(47.01, 28.86, 12f, System.currentTimeMillis())
        val device =
            TrackerListItemUiModel(
                "test",
                "Тестовый Tracker",
                TrackerConnectionUiState.Online,
                "Онлайн",
                "Только что",
                "78%",
            )
        compose.setContent {
            CareTrackTheme {
                DeviceDetailsScreen(
                    deviceId = "test",
                    state = DevicesUiState.Content(listOf(device)),
                    onBack = {},
                    onRetry = {},
                    locationState = DeviceLocationState("test", point, false, evaluatedAtMillis = point.timestamp),
                    mapContent = { value, kind, modifier -> DevicePositionMap(value, modifier, style, kind) },
                )
            }
        }
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("К позиции").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("К позиции").assertIsDisplayed()
        compose.onNodeWithText("К позиции").performClick()
        val settleMillis = InstrumentationRegistry.getArguments().getString("mapSettleMillis")?.toLongOrNull() ?: 0
        if (settleMillis > 0) android.os.SystemClock.sleep(settleMillis.coerceAtMost(5_000))
        val screenshot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "native-map.png")
        file.outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
