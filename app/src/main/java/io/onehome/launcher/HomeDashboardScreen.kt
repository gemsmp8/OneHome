package io.onehome.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun HomeDashboardScreen(
    clockFace: Int,
    favorites: List<LauncherApp>,
    widgetHost: android.appwidget.AppWidgetHost,
    widgetIds: List<Int>,
    onLaunch: (LauncherApp) -> Unit,
    onSettings: () -> Unit,
    onManageFavorites: () -> Unit,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 28.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        java.text.SimpleDateFormat("EEEE, MMMM d", java.util.Locale.getDefault()).format(java.util.Date()),
                        color = Color.White.copy(.84f),
                        fontSize = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "⚙",
                        color = Color.White,
                        fontSize = 24.sp,
                        modifier = Modifier.clickable(onClick = onSettings).padding(10.dp)
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    ClockFace(clockFace, large = true)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Favorites", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    TextButton(onClick = onManageFavorites) { Text("Edit", color = Color.White.copy(.88f)) }
                }
                if (favorites.isEmpty()) {
                    Text("Choose apps to keep here.", color = Color.White.copy(.78f), fontSize = 14.sp)
                } else {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        favorites.forEach { app -> AppIcon(app, onClick = { onLaunch(app) }, compact = true) }
                    }
                }
            }
            if (widgetIds.isNotEmpty()) {
                item { Text("At a glance", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp)) }
                items(widgetIds, key = { "widget-$it" }) { widgetId -> HomeWidget(widgetHost, widgetId, onRemoveWidget) }
            }
            item {
                TextButton(onClick = onAddWidget, modifier = Modifier.padding(top = 4.dp)) {
                    Text("＋ Add a widget", color = Color.White, fontSize = 16.sp)
                }
            }
        }
    }
}
