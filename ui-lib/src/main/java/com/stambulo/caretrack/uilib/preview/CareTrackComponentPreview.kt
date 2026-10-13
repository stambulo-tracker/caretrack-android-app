@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.uilib.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.uilib.component.CareTrackInfoChip
import com.stambulo.caretrack.uilib.component.CareTrackMetric
import com.stambulo.caretrack.uilib.component.CareTrackScreen
import com.stambulo.caretrack.uilib.component.CareTrackStateKind
import com.stambulo.caretrack.uilib.component.CareTrackStatePane
import com.stambulo.caretrack.uilib.component.CareTrackStatusIndicator
import com.stambulo.caretrack.uilib.component.CareTrackStatusTone
import com.stambulo.caretrack.uilib.component.CareTrackSurfaceCard
import com.stambulo.caretrack.uilib.theme.CareTrackTheme

@Composable
private fun ComponentCatalog() {
    CareTrackScreen {
        Column(
            modifier = Modifier.padding(CareTrackTokens.spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.large),
        ) {
            Text(
                text = "CareTrack UI",
                style = CareTrackTokens.typography.screenTitle,
                color = CareTrackTokens.colors.textPrimary,
            )
            CareTrackSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(CareTrackTokens.spacing.large),
                    verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.medium),
                ) {
                    CareTrackStatusIndicator("Онлайн", CareTrackStatusTone.Positive)
                    CareTrackStatusIndicator("Связь потеряна", CareTrackStatusTone.Warning)
                    CareTrackStatusIndicator("Офлайн", CareTrackStatusTone.Negative)
                    Row(horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small)) {
                        CareTrackInfoChip("Заряд: 78%")
                        CareTrackInfoChip("Режим: PRECISE")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CareTrackMetric("3", "устройства")
                        CareTrackMetric("2", "онлайн", tone = CareTrackStatusTone.Positive)
                        CareTrackMetric("1", "не в сети", tone = CareTrackStatusTone.Negative)
                    }
                }
            }
            CareTrackStatePane(
                title = "Устройства не найдены",
                message = "Подключённые Tracker появятся здесь",
                kind = CareTrackStateKind.Empty,
            )
        }
    }
}

@Preview(name = "Components — Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun ComponentCatalogLightPreview() {
    CareTrackTheme(darkTheme = false) {
        ComponentCatalog()
    }
}

@Preview(name = "Components — Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun ComponentCatalogDarkPreview() {
    CareTrackTheme(darkTheme = true) {
        ComponentCatalog()
    }
}
