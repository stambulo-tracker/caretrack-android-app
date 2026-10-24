package com.stambulo.caretrack

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationCard
import com.stambulo.caretrack.feature.trackerdetails.DeviceLocationState
import com.stambulo.caretrack.uilib.theme.CareTrackTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

class DeviceLocationCardTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun showsCoordinatesAccuracyAndRetainsPointOnRefreshFailure() {
        val point = DeviceLocation(47.01, 28.86, 12f, 1_000)
        val state = mutableStateOf(DeviceLocationState("phone", point, false, evaluatedAtMillis = 2_000))
        compose.setContent { CareTrackTheme { DeviceLocationCard(state.value, "PRECISE", {}) } }
        compose.onNodeWithText("Координаты: 47.010000, 28.860000").assertIsDisplayed()
        compose.onNodeWithText("Точность: ± 12 м").assertIsDisplayed()
        compose.onNodeWithText("Свежая позиция").assertIsDisplayed()
        saveScreenshot("latest-location.png")
        compose.runOnIdle { state.value = state.value.copy(hasError = true, evaluatedAtMillis = 100_000) }
        compose.onNodeWithText("Координаты: 47.010000, 28.860000").assertIsDisplayed()
        compose.onNodeWithText("Устаревшая позиция").assertIsDisplayed()
        compose.onNodeWithText("Не удалось обновить. Показана ранее полученная позиция.").assertIsDisplayed()
        saveScreenshot("cached-location.png")
    }

    @Test fun emptyAndErrorAreDifferentStates() {
        val state = mutableStateOf(DeviceLocationState("phone", isLoading = false))
        compose.setContent { CareTrackTheme { DeviceLocationCard(state.value, "IDLE", {}) } }
        compose.onNodeWithText("Tracker ещё не передал координаты").assertIsDisplayed()
        compose.runOnIdle { state.value = state.value.copy(hasError = true) }
        compose.onNodeWithText("Tracker ещё не передал координаты").assertDoesNotExist()
        compose.onNodeWithText("Не удалось загрузить геопозицию").assertIsDisplayed()
        compose.onNodeWithText("Повторить").assertIsDisplayed()
    }

    private fun saveScreenshot(name: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, name)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
