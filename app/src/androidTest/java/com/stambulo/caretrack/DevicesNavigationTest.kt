package com.stambulo.caretrack

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.platform.app.InstrumentationRegistry
import com.stambulo.caretrack.data.repository.TrackingMode
import com.stambulo.caretrack.feature.trackerdetails.DeviceDetailsScreen
import com.stambulo.caretrack.feature.trackerlist.DevicesRoute
import com.stambulo.caretrack.feature.trackerlist.DevicesUiState
import com.stambulo.caretrack.feature.trackerlist.ModeCommandPhase
import com.stambulo.caretrack.feature.trackerlist.ModeCommandState
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import com.stambulo.caretrack.uilib.theme.CareTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class DevicesNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val google = device("google-id", "Google", "78%")
    private val oppo = device("oppo-id", "OPPO", "24%")
    private val state = mutableStateOf<DevicesUiState>(DevicesUiState.Content(listOf(google, oppo)))

    @Test
    fun deleteDialogCancelAndBusyConfirmation() {
        var calls = 0
        state.value = DevicesUiState.Content(listOf(google.copy(connectionState = TrackerConnectionUiState.Offline)))
        val busy = mutableStateOf<Set<String>>(emptySet())
        compose.setContent {
            CareTrackTheme {
                DevicesRoute(state = state.value, onRetry = {}, deleting = busy.value, onDelete = {
                    calls++
                    busy.value = setOf(it)
                })
            }
        }
        compose.onNodeWithTag("tracker-card-google-id").performSemanticsAction(SemanticsActions.OnLongClick)
        compose.onNodeWithText("Отмена").performClick()
        assertEquals(0, calls)
        compose.onNodeWithTag("tracker-card-google-id").performSemanticsAction(SemanticsActions.OnLongClick)
        compose.onNodeWithText("Удалить").performClick()
        compose.onNodeWithText("Удалить").assertIsNotEnabled()
        assertEquals(1, calls)
    }

    @Test
    fun onlineDeviceLongPressDoesNotOpenAnythingButClickOpensDetails() {
        showRoute()
        compose.onNodeWithTag("tracker-card-google-id").performTouchInput { longClick() }
        compose.onNodeWithText("Удалить трекер?").assertDoesNotExist()
        compose.onNodeWithText("OPPO").assertIsDisplayed()
        compose.onNodeWithTag("device-overview").assertDoesNotExist()
        compose.onNodeWithText("Google").performClick()
        compose.onNodeWithText("78%").assertIsDisplayed()
    }

    @Test
    fun opensSelectedDeviceAndReturnsWithBackButton() {
        showRoute()
        compose.onNodeWithText("Google").performClick()
        compose.onNodeWithText("78%").assertIsDisplayed()
        val screenshot = compose.onRoot().captureToImage().asAndroidBitmap()
        val cacheDir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val screenshotFile = File(cacheDir, "device-details.png")
        screenshotFile.outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        compose.onNodeWithText("OPPO").assertDoesNotExist()
        compose.onNodeWithText("Быстрые действия").assertDoesNotExist()
        compose.onNodeWithText("Диагностика и статус").assertDoesNotExist()
        compose.onNodeWithText("Версия 2.3.4").assertIsDisplayed()
        compose.onAllNodesWithText("Google").assertCountEquals(1)
        val overview = compose.onNodeWithTag("device-overview").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(overview.height <= 190 * compose.activity.resources.displayMetrics.density)
        val header = compose.onNodeWithTag("device-details-header").fetchSemanticsNode().boundsInRoot
        val battery = compose.onNodeWithText("78%").fetchSemanticsNode().boundsInRoot
        val name = compose.onNodeWithText("Google").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(battery.left > name.right)
        org.junit.Assert.assertTrue(battery.top >= header.top && battery.bottom <= header.bottom)
        val frequency = compose.onNodeWithText("Частота обновлений").fetchSemanticsNode().boundsInRoot
        val location = compose.onNodeWithText("Последняя геопозиция").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(frequency.bottom < location.top)
        compose.onNodeWithContentDescription("Назад").performScrollTo().performClick()
        compose.onNodeWithText("Ваши устройства").assertIsDisplayed()
        compose.onNodeWithText("OPPO").performScrollTo().performClick()
        compose.onNodeWithText("24%").assertIsDisplayed()
        compose.onNodeWithText("Google").assertDoesNotExist()
    }

    @Test
    fun systemBackReturnsToList() {
        showRoute()
        compose.onNodeWithText("OPPO").performScrollTo().performClick()
        compose.onNodeWithText("24%").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Ваши устройства").assertIsDisplayed()
    }

    @Test
    fun offlineDeviceIsClickableAndHidesBatteryAndTrackingMode() {
        val offlineDevice =
            device(
                id = "offline-id",
                name = "Offline tracker",
                battery = "24%",
                connectionState = TrackerConnectionUiState.Offline,
            )
        state.value = DevicesUiState.Content(listOf(offlineDevice))
        showRoute()

        compose.onNodeWithTag("tracker-card-offline-id").assertHasClickAction()
        compose.onNodeWithText("Offline tracker").assertIsDisplayed()
        compose.onNodeWithText("Офлайн").assertIsDisplayed()
        compose.onNodeWithText("24%").assertDoesNotExist()
        compose.onNodeWithText("PRECISE · 10 сек").assertDoesNotExist()
    }

    @Test
    fun statusChangeUpdatesCardAvailabilityAndVisibleData() {
        state.value = DevicesUiState.Content(listOf(google))
        showRoute()
        compose.onNodeWithTag("tracker-card-google-id").assertHasClickAction()
        compose.onNodeWithText("78%").assertIsDisplayed()
        compose.onNodeWithText("PRECISE · 10 сек").assertIsDisplayed()

        compose.runOnIdle {
            state.value =
                DevicesUiState.Content(
                    listOf(
                        google.copy(
                            connectionState = TrackerConnectionUiState.Offline,
                            connectionLabel = "Офлайн",
                        ),
                    ),
                )
        }
        compose.onNodeWithTag("tracker-card-google-id").assertHasClickAction()
        compose.onNodeWithText("78%").assertDoesNotExist()
        compose.onNodeWithText("PRECISE · 10 сек").assertDoesNotExist()

        compose.runOnIdle {
            state.value = DevicesUiState.Content(listOf(google))
        }
        compose.onNodeWithTag("tracker-card-google-id").assertHasClickAction()
        compose.onNodeWithText("78%").assertIsDisplayed()
        compose.onNodeWithText("PRECISE · 10 сек").assertIsDisplayed()
    }

    @Test
    fun disappearedDeviceShowsMissingStateAndCanReturn() {
        showRoute()
        compose.onNodeWithText("Google").performClick()
        compose.runOnIdle { state.value = DevicesUiState.Content(listOf(oppo)) }
        compose.onNodeWithText("Устройство не найдено").assertIsDisplayed()
        compose.onNodeWithText("78%").assertDoesNotExist()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithText("OPPO").assertIsDisplayed()
    }

    @Test
    fun trackingModesSendSelectedDeviceAndWaitForConfirmation() {
        var sent: Pair<String, TrackingMode>? = null
        var observedDevice: String? = null
        val commands = mutableStateOf<Map<String, ModeCommandState>>(emptyMap())
        compose.setContent {
            CareTrackTheme {
                DevicesRoute(
                    state = state.value,
                    onRetry = {},
                    modeCommands = commands.value,
                    onObservedDeviceChange = { observedDevice = it },
                    onTrackingModeChange = { id, mode ->
                        sent = id to mode
                        commands.value = mapOf(id to ModeCommandState(mode, ModeCommandPhase.Waiting))
                    },
                )
            }
        }
        compose.onNodeWithText("Google").performClick()
        compose.runOnIdle { assertEquals("google-id", observedDevice) }
        compose.onNodeWithContentDescription("COARSE").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("google-id" to TrackingMode.COARSE, sent) }
        compose.onNodeWithContentDescription("PRECISE").assertIsSelected()
        compose.onNodeWithTag("device-confirmed-mode").assertContentDescriptionEquals("Подтверждённый режим: PRECISE")
        compose.onNodeWithText("PRECISE → COARSE").assertIsDisplayed()
        compose.onNodeWithTag("mode-command-elapsed").assertIsDisplayed()
        compose.onNodeWithContentDescription("COARSE").assertIsNotEnabled()
        compose.runOnIdle {
            state.value = DevicesUiState.Content(listOf(google.copy(trackingModeLabel = "COARSE"), oppo))
            commands.value = mapOf("google-id" to ModeCommandState(TrackingMode.COARSE, ModeCommandPhase.Confirmed))
        }
        compose.onNodeWithContentDescription("COARSE").assertIsSelected()
        compose.onNodeWithTag("device-confirmed-mode").assertContentDescriptionEquals("Подтверждённый режим: COARSE")
        compose.onNodeWithText("COARSE ✓").assertIsDisplayed()
        compose.onNodeWithTag("mode-command-elapsed").assertDoesNotExist()
        compose.onNodeWithContentDescription("IDLE").assertHasClickAction()
        compose.onNodeWithContentDescription("Назад").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(null, observedDevice) }
    }

    private fun showRoute() {
        compose.setContent {
            CareTrackTheme { DevicesRoute(state = state.value, onRetry = {}) }
        }
    }

    @Test
    fun longNameAndMissingMetadataKeepHeaderUsable() {
        val longName = "OPPO CPH2743 " + "Long device name ".repeat(8)
        compose.setContent {
            CareTrackTheme {
                DeviceDetailsScreen(
                    deviceId = google.deviceId,
                    state =
                        DevicesUiState.Content(
                            listOf(google.copy(name = longName, appVersion = null, batteryLabel = "Нет данных")),
                            isBackendAvailable = false,
                        ),
                    onBack = {},
                    onRetry = {},
                )
            }
        }
        compose.onAllNodesWithText(longName).assertCountEquals(1)
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(longName).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(1, layouts.single().lineCount)
        org.junit.Assert.assertTrue(layouts.single().isLineEllipsized(0))
        compose.onNodeWithTag("device-details-battery").assertIsDisplayed()
        compose.onNodeWithText("78%").assertDoesNotExist()
        compose.onNodeWithText("Версия: нет данных").assertIsDisplayed()
        compose.onNodeWithText("Сервер недоступен").assertIsDisplayed()
        compose.onNodeWithText("Онлайн").assertIsDisplayed()
        compose.onNodeWithContentDescription("COARSE").assertIsNotEnabled()
    }

    @Test
    fun selectedDeviceSurvivesSavedStateRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            CareTrackTheme { DevicesRoute(state = state.value, onRetry = {}) }
        }
        compose.onNodeWithText("OPPO").performScrollTo().performClick()
        compose.onNodeWithText("24%").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("24%").assertIsDisplayed()
        compose.onNodeWithText("Google").assertDoesNotExist()
    }

    private fun device(
        id: String,
        name: String,
        battery: String,
        connectionState: TrackerConnectionUiState = TrackerConnectionUiState.Online,
    ) = TrackerListItemUiModel(
        deviceId = id,
        name = name,
        connectionState = connectionState,
        connectionLabel =
            when (connectionState) {
                TrackerConnectionUiState.Online -> "Онлайн"
                TrackerConnectionUiState.ConnectionLost -> "Связь потеряна"
                TrackerConnectionUiState.Offline -> "Офлайн"
            },
        lastSeenLabel = "Нет данных",
        batteryLabel = battery,
        trackingModeLabel = "PRECISE",
        appVersion = "2.3.4",
    )
}
