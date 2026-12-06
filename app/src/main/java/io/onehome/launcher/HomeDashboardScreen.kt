package io.onehome.launcher

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun HomeDashboardScreen(
    clockFace: Int,
    profileName: String,
    profileIndex: Int,
    profileNames: List<String>,
    isGuest: Boolean,
    favorites: List<LauncherApp>,
    widgetHost: android.appwidget.AppWidgetHost,
    widgetIds: List<Int>,
    onLaunch: (LauncherApp) -> Unit,
    onSwitchProfile: (Int) -> Unit,
    onChooseWallpaper: () -> Unit,
    onSettings: () -> Unit,
    onManageFavorites: () -> Unit,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        if (landscape) {
            Row(Modifier.fillMaxSize().padding(start = 38.dp, end = 38.dp, top = 24.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(30.dp)) {
                Column(Modifier.weight(1.05f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    ProfileRail(profileName, profileIndex, profileNames, isGuest, onSwitchProfile, onChooseWallpaper, onSettings)
                    AnimatedContent(clockFace, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) }, label = "face-home") { face ->
                        Column(Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ClockFace(face, large = true)
                            if (face == 11) Text("A moment at home", color = Color.White.copy(.76f), fontSize = 14.sp)
                        }
                    }
                    if (!isGuest) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            favorites.take(6).forEach { AppIcon(it, onClick = { onLaunch(it) }, compact = true) }
                            Text("＋", color = Color.White, fontSize = 25.sp, modifier = Modifier.clickable(onClick = onManageFavorites).padding(10.dp))
                        }
                    } else Text("Shared display", color = Color.White.copy(.8f), fontSize = 14.sp)
                }
                Column(Modifier.weight(.95f).fillMaxHeight()) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("At home", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text("${java.text.SimpleDateFormat("EEE, MMM d", java.util.Locale.getDefault()).format(java.util.Date())}", color = Color.White.copy(.8f), fontSize = 13.sp)
                    }
                    if (clockFace == 8 || clockFace == 10) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            InfoTile("68°", "Living room", Modifier.weight(1f))
                            InfoTile("Clear", "Outside", Modifier.weight(1f))
                        }
                    }
                    if (widgetIds.isNotEmpty()) {
                        LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                            items(widgetIds, key = { "widget-$it" }) { HomeWidget(widgetHost, it, onRemoveWidget) }
                        }
                    } else {
                        Column(Modifier.weight(1f, fill = false).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
                            Text("Your home, at a glance", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Light)
                            Text("Add widgets for the things you check most.", color = Color.White.copy(.76f), fontSize = 14.sp, modifier = Modifier.padding(top = 7.dp))
                        }
                    }
                    if (!isGuest) TextButton(onClick = onAddWidget, modifier = Modifier.align(Alignment.End)) { Text("＋ Add widget", color = Color.White) }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentPadding = PaddingValues(top = 18.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item { ProfileRail(profileName, profileIndex, profileNames, isGuest, onSwitchProfile, onChooseWallpaper, onSettings) }
                item { Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.CenterStart) { ClockFace(clockFace, large = true) } }
                if (!isGuest) item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Favorites", color = Color.White, fontSize = 19.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = onManageFavorites) { Text("Edit", color = Color.White) }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { favorites.take(6).forEach { AppIcon(it, { onLaunch(it) }, true) } }
                }
                if (!isGuest && widgetIds.isNotEmpty()) {
                    item { Text("At a glance", color = Color.White, fontSize = 19.sp, modifier = Modifier.padding(top = 8.dp)) }
                    items(widgetIds, key = { "widget-$it" }) { HomeWidget(widgetHost, it, onRemoveWidget) }
                }
                if (!isGuest) item { TextButton(onClick = onAddWidget) { Text("＋ Add widget", color = Color.White) } }
            }
        }
    }
}

@Composable
private fun ProfileRail(name: String, selected: Int, names: List<String>, guest: Boolean, onSelect: (Int) -> Unit, onWallpaper: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        names.forEachIndexed { index, label ->
            Box(Modifier.size(if (selected == index) 38.dp else 32.dp).clip(CircleShape)
                .background(if (selected == index) Color.White.copy(.34f) else Color.Black.copy(.25f))
                .clickable { onSelect(index) }, contentAlignment = Alignment.Center) {
                Text(if (index == 2) "•" else label.firstOrNull()?.uppercase() ?: "•", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Column(Modifier.weight(1f).padding(start = 3.dp)) {
            Text(if (guest) "Guest · Shared" else name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text("HOMEVIEW", color = Color.White.copy(.7f), fontSize = 9.sp, letterSpacing = 2.sp)
        }
        Text("▧", color = Color.White, fontSize = 21.sp, modifier = Modifier.clickable(enabled = !guest, onClick = onWallpaper).padding(8.dp))
        Text("⚙", color = Color.White, fontSize = 21.sp, modifier = Modifier.clickable(onClick = onSettings).padding(8.dp))
    }
}

@Composable
private fun InfoTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.heightIn(min = 70.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(Color.Black.copy(.20f)).padding(horizontal = 16.dp, vertical = 11.dp)) {
        Text(value, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Light)
        Text(label, color = Color.White.copy(.76f), fontSize = 11.sp)
    }
}

