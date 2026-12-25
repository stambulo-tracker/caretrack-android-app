@file:Suppress("FunctionNaming")

package com.stambulo.caretrack.feature.trackerlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.stambulo.caretrack.R
import com.stambulo.caretrack.data.repository.DeviceLocation
import com.stambulo.caretrack.designtokens.CareTrackTokens
import com.stambulo.caretrack.uilib.component.CareTrackScreen
import com.stambulo.caretrack.uilib.component.CareTrackSurfaceCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun DeviceHistoryScreen(
    name: String?,
    history: DeviceHistoryState,
    onBack: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    CareTrackScreen {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(CareTrackTokens.spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.medium),
        ) {
            item {
                TextButton(onClick = onBack) { Text("‹  Назад") }
                Text(name ?: stringResource(R.string.device_history), style = CareTrackTokens.typography.screenTitle)
                Text("История координат", style = CareTrackTokens.typography.caption)
            }
            if (history.locations.isEmpty() && !history.isLoading) {
                item { Text(if (history.hasError) "Не удалось загрузить историю." else "История координат пуста.") }
                if (history.hasError) item { TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) } }
            }
            itemsIndexed(history.locations) { index, location ->
                HistoryLocationCard(index + 1, location)
            }
            if (history.isLoading) item { Text("Загрузка истории…") }
            if (history.nextCursor != null && !history.isLoading) {
                item { TextButton(onClick = onLoadMore) { Text("Загрузить ещё") } }
            }
            if (history.hasError && history.locations.isNotEmpty()) {
                item { TextButton(onClick = onLoadMore) { Text("Не удалось загрузить дальше. Повторить") } }
            }
        }
    }
}

@Composable
private fun HistoryLocationCard(
    index: Int,
    location: DeviceLocation,
) {
    val time =
        DateTimeFormatter
            .ofPattern("d MMM yyyy, HH:mm:ss", Locale.forLanguageTag("ru"))
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(location.timestamp))
    CareTrackSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(CareTrackTokens.spacing.large),
            verticalArrangement = Arrangement.spacedBy(CareTrackTokens.spacing.extraSmall),
        ) {
            Text("Точка $index", style = CareTrackTokens.typography.cardTitle)
            Text(String.format(Locale.US, "%.6f, %.6f", location.latitude, location.longitude))
            Text(time, style = CareTrackTokens.typography.caption, color = CareTrackTokens.colors.textMuted)
            location.accuracy?.let { Text("Точность: ${it.toInt()} м", style = CareTrackTokens.typography.caption) }
        }
    }
}
