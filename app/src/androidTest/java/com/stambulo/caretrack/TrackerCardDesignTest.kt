package com.stambulo.caretrack

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.feature.trackerlist.TrackerCard
import com.stambulo.caretrack.feature.trackerlist.TrackerConnectionUiState
import com.stambulo.caretrack.feature.trackerlist.TrackerListItemUiModel
import com.stambulo.caretrack.uilib.theme.CareTrackTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.io.File

class TrackerCardDesignTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun allModesShowTheirFrequencyWithoutPrefix() {
        compose.setContent {
            CareTrackTheme {
                Surface(color = CareTrackTokens.colors.background) {
                    Column(Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf("IDLE", "COARSE", "MEDIUM", "PRECISE").forEach { mode -> TrackerCard(device(mode)) }
                    }
                }
            }
        }
        listOf("IDLE · 1 час", "COARSE · 10 мин", "MEDIUM · 2 мин", "PRECISE · 10 сек").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
        compose.onNodeWithText("Режим:", substring = true).assertDoesNotExist()
        saveScreenshot("tracking-cards-v2.png")
    }

    @Test fun narrowCardWithLargeTextDoesNotClipFrequency() {
        compose.setContent {
            CareTrackTheme {
                val density = LocalDensity.current.density
                CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.5f)) {
                    TrackerCard(device("PRECISE").copy(name = "Google sdk_gphone16k_x86_64"), modifier = Modifier.width(280.dp))
                }
            }
        }
        compose.onNodeWithText("PRECISE · 10 сек").assertIsDisplayed()
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("PRECISE · 10 сек").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        assertFalse(results.single().hasVisualOverflow)
        compose.onNodeWithText("78%").assertIsDisplayed()
        saveScreenshot("tracking-card-narrow-v2.png")
    }

    private fun saveScreenshot(name: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, name)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun device(mode: String) =
        TrackerListItemUiModel(
            deviceId = mode,
            name = "Galaxy S24",
            connectionState = TrackerConnectionUiState.Online,
            connectionLabel = "Онлайн",
            lastSeenLabel = "Обновлено 2 мин. назад",
            batteryLabel = "78%",
            trackingModeLabel = mode,
        )
}
