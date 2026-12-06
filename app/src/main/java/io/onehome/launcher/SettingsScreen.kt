package io.onehome.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Checkbox
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsScreen(
    apps: List<LauncherApp>,
    galleryAccess: Boolean,
    galleryEnabled: Boolean,
    availablePhotoCount: Int,
    clockFace: Int,
    profileName: String,
    isGuest: Boolean,
    pinnedPackages: Set<String>,
    onBack: () -> Unit,
    onRequestGalleryAccess: () -> Unit,
    onGalleryEnabledChange: (Boolean) -> Unit,
    onCyclePhoto: () -> Unit,
    onChooseWallpaper: () -> Unit,
    onProfileNameChange: (String) -> Unit,
    onClockFaceChange: (Int) -> Unit,
    onPinnedPackagesChange: (Set<String>) -> Unit,
    onAddWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 24.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("‹  Home", color = Color.White, fontSize = 16.sp) }
                Text("Settings", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 8.dp))
            }
        }
        item { SettingsSectionTitle("Background") }
        item {
            Text("Profile wallpaper", color = Color.White.copy(.78f), fontSize = 14.sp)
            TextButton(onClick = onChooseWallpaper, enabled = !isGuest) { Text("Choose a photo…", color = Color.White) }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                    Text("Use gallery photos", color = Color.White, fontSize = 16.sp)
                    Text(
                        if (galleryAccess) "${availablePhotoCount} accessible photos" else "Permission is needed to show your photos",
                        color = Color.White.copy(.72f), fontSize = 13.sp
                    )
                }
                Switch(
                    checked = galleryEnabled,
                    onCheckedChange = onGalleryEnabledChange
                )
            }
        }
        item {
            TextButton(
                onClick = if (galleryAccess) onCyclePhoto else onRequestGalleryAccess,
                enabled = !galleryAccess || availablePhotoCount > 0
            ) {
                Text(
                    when {
                        !galleryAccess -> "Grant photo access"
                        availablePhotoCount == 0 -> "No accessible photos to cycle"
                        else -> "Show another recent photo"
                    },
                    color = Color.White
                )
            }
        }
        item { SettingsSectionTitle("Clock") }
        item {
            Text(if (isGuest) "Guest display" else "Profile name", color = Color.White.copy(.78f), fontSize = 14.sp)
            if (!isGuest) TextField(value = profileName, onValueChange = onProfileNameChange, singleLine = true, label = { Text("Name") })
            else Text("Shared view hides personal favorites and widgets.", color = Color.White, fontSize = 14.sp)
        }
        item {
            Text("Choose a clock face", color = Color.White.copy(.78f), fontSize = 14.sp)
        }
        items(clockFaceNames.indices.toList(), key = { "clock-face-$it" }) { index ->
            Row(
                Modifier.fillMaxWidth().clickable { onClockFaceChange(index) }.padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Checkbox(checked = clockFace == index, onCheckedChange = { onClockFaceChange(index) })
                Box(Modifier.width(106.dp).height(62.dp), contentAlignment = Alignment.CenterStart) { ClockFace(index) }
                Text(clockFaceNames[index], color = Color.White, fontSize = 15.sp)
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Favorite apps", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text("${pinnedPackages.size} selected", color = Color.White.copy(.72f), fontSize = 13.sp)
            }
            Text("Shown on Home. Select up to 8.", color = Color.White.copy(.72f), fontSize = 13.sp)
        }
        items(if (isGuest) emptyList() else apps, key = { "favorite-${it.packageName}-${it.className}" }) { app ->
            val selected = app.packageName in pinnedPackages
            val canAdd = pinnedPackages.size < HomePreferences.DEFAULT_FAVORITE_COUNT
            Row(
                Modifier.fillMaxWidth()
                    .clickable(enabled = selected || canAdd) {
                        val next = pinnedPackages.toMutableSet()
                        if (selected) next.remove(app.packageName) else next.add(app.packageName)
                        onPinnedPackagesChange(next)
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = selected,
                    enabled = selected || canAdd,
                    onCheckedChange = { checked ->
                        val next = pinnedPackages.toMutableSet()
                        if (checked) next.add(app.packageName) else next.remove(app.packageName)
                        onPinnedPackagesChange(next)
                    }
                )
                Text(app.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (!isGuest) {
            item { SettingsSectionTitle("Widgets") }
            item {
                Text("Android widgets keep their provider's own update and configuration behavior.", color = Color.White.copy(.76f), fontSize = 14.sp)
                TextButton(onClick = onAddWidget) { Text("Add Android widget", color = Color.White) }
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        title,
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
    )
}

