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
import com.stambulo.caretrack.uilib.component.CtInfoChip
import com.stambulo.caretrack.uilib.component.CtMetric
import com.stambulo.caretrack.uilib.component.CtScreen
import com.stambulo.caretrack.uilib.component.CtStateKind
import com.stambulo.caretrack.uilib.component.CtStatePane
import com.stambulo.caretrack.uilib.component.CtStatusIndicator
import com.stambulo.caretrack.uilib.component.CtStatusTone
import com.stambulo.caretrack.uilib.component.CtSurfaceCard
import com.stambulo.caretrack.uilib.theme.CareTrackTheme

@Composable
private fun ComponentCatalog() {
    CtScreen {
        Column(
            modifier = Modifier.padding(CareTrackTokens.spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.large),
        ) {
            Text(
                text = "CareTrack UI",
                style = CareTrackTokens.typography.screenTitle,
                color = CareTrackTokens.colors.textPrimary,
            )
            CtSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(CareTrackTokens.spacing.large),
                    verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.medium),
                ) {
                    CtStatusIndicator("Онлайн", CtStatusTone.Positive)
                    CtStatusIndicator("Связь потеряна", CtStatusTone.Warning)
                    CtStatusIndicator("Офлайн", CtStatusTone.Negative)
                    Row(horizontalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.small)) {
                        CtInfoChip("Заряд: 78%")
                        CtInfoChip("Режим: PRECISE")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CtMetric("3", "устройства")
                        CtMetric("2", "онлайн", tone = CtStatusTone.Positive)
                        CtMetric("1", "не в сети", tone = CtStatusTone.Negative)
                    }
                }
            }
            CtStatePane(
                title = "Устройства не найдены",
                message = "Подключённые Tracker появятся здесь",
                kind = CtStateKind.Empty,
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
