package io.onehome.launcher

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class HomeDestination { HOME, LIBRARY }

@Composable
internal fun HomeScreen(
    appRepository: AppRepository,
    onLaunch: (LauncherApp) -> Unit,
    widgetHost: android.appwidget.AppWidgetHost,
    widgetIds: List<Int>,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    refreshVersion: Int
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val preferences = remember { HomePreferences(context) }
    val gallery = remember { GalleryRepository(context) }
    var apps by remember { mutableStateOf<List<LauncherApp>>(emptyList()) }
    var appsLoaded by remember { mutableStateOf(false) }
    var galleryAccess by remember { mutableStateOf(gallery.hasAccess()) }
    var galleryEnabled by remember { mutableStateOf(preferences.galleryBackgroundEnabled) }
    var recentPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var photoIndex by remember { mutableIntStateOf(0) }
    var photoBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var clockFace by remember { mutableIntStateOf(preferences.clockFace) }
    var pinnedPackages by remember { mutableStateOf<Set<String>?>(null) }
    var destination by rememberSaveable { mutableStateOf(HomeDestination.HOME) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }

    val photoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        galleryAccess = gallery.hasAccess()
        if (galleryAccess) {
            galleryEnabled = true
            preferences.galleryBackgroundEnabled = true
        }
    }

    fun requestPhotoAccess() = photoPermissionLauncher.launch(gallery.permissionNames())

    LaunchedEffect(refreshVersion) {
        galleryAccess = gallery.hasAccess()
        apps = withContext(Dispatchers.IO) { appRepository.loadApps() }
        appsLoaded = true
        if (pinnedPackages == null && apps.isNotEmpty()) pinnedPackages = preferences.pinnedPackages(apps)
        if (!preferences.galleryPermissionPrompted) {
            preferences.galleryPermissionPrompted = true
            if (!galleryAccess) requestPhotoAccess()
        }
        recentPhotos = if (galleryAccess && galleryEnabled) {
            withContext(Dispatchers.IO) { gallery.recentPhotos() }
        } else emptyList()
        if (photoIndex >= recentPhotos.size) photoIndex = 0
    }

    LaunchedEffect(recentPhotos, photoIndex) {
        val uri = recentPhotos.getOrNull(photoIndex)
        photoBitmap = withContext(Dispatchers.IO) {
            uri?.let {
                gallery.loadPhoto(
                    it,
                    context.resources.displayMetrics.widthPixels,
                    context.resources.displayMetrics.heightPixels
                )
            }
        }
    }

    LaunchedEffect(galleryEnabled, galleryAccess) {
        if (!galleryEnabled || !galleryAccess) {
            recentPhotos = emptyList()
            photoBitmap = null
        } else if (appsLoaded && recentPhotos.isEmpty()) {
            recentPhotos = withContext(Dispatchers.IO) { gallery.recentPhotos() }
        }
    }

    BackHandler(enabled = settingsOpen || destination != HomeDestination.HOME) {
        if (settingsOpen) settingsOpen = false else destination = HomeDestination.HOME
    }

    val fallbackBackground = remember { wallpaperBitmap().asImageBitmap() }
    val background = photoBitmap?.asImageBitmap() ?: fallbackBackground
    val selectedPackages = pinnedPackages ?: emptySet()

    Box(Modifier.fillMaxSize().background(Color(0xFF18252C))) {
        Image(background, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x22101820), Color(0x99101820)))))

        if (settingsOpen) {
            SettingsScreen(
                apps = apps,
                galleryAccess = galleryAccess,
                galleryEnabled = galleryEnabled,
                availablePhotoCount = recentPhotos.size,
                clockFace = clockFace,
                pinnedPackages = selectedPackages,
                onBack = { settingsOpen = false },
                onRequestGalleryAccess = ::requestPhotoAccess,
                onGalleryEnabledChange = { enabled ->
                    if (enabled && !gallery.hasAccess()) requestPhotoAccess()
                    else {
                        galleryEnabled = enabled
                        preferences.galleryBackgroundEnabled = enabled
                    }
                },
                onCyclePhoto = {
                    if (recentPhotos.isNotEmpty()) photoIndex = (photoIndex + 1) % recentPhotos.size
                },
                onClockFaceChange = {
                    clockFace = it
                    preferences.clockFace = it
                },
                onPinnedPackagesChange = { next ->
                    pinnedPackages = next
                    preferences.setPinnedPackages(next)
                },
                onAddWidget = onAddWidget,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (destination) {
                        HomeDestination.HOME -> HomeDashboardScreen(
                            clockFace = clockFace,
                            favorites = apps.filter { it.packageName in selectedPackages }.take(HomePreferences.DEFAULT_FAVORITE_COUNT),
                            widgetHost = widgetHost,
                            widgetIds = widgetIds,
                            onLaunch = onLaunch,
                            onSettings = {
                                focusManager.clearFocus()
                                settingsOpen = true
                            },
                            onManageFavorites = {
                                focusManager.clearFocus()
                                settingsOpen = true
                            },
                            onAddWidget = onAddWidget,
                            onRemoveWidget = onRemoveWidget,
                            modifier = Modifier.fillMaxSize()
                        )
                        HomeDestination.LIBRARY -> AppLibraryScreen(
                            apps = apps,
                            loading = !appsLoaded,
                            onLaunch = onLaunch,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                PrimaryNavigation(
                    destination = destination,
                    onSelect = {
                        focusManager.clearFocus()
                        destination = it
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun PrimaryNavigation(
    destination: HomeDestination,
    onSelect: (HomeDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.height(58.dp).background(Color(0xE8202A30), RoundedCornerShape(29.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val items = listOf(Triple(HomeDestination.HOME, "⌂", "Home"), Triple(HomeDestination.LIBRARY, "▦", "Library"))
        items.forEach { (target, glyph, label) ->
            val selected = destination == target
            Column(
                Modifier.weight(1f).height(50.dp)
                    .background(if (selected) Color.White.copy(.18f) else Color.Transparent, RoundedCornerShape(25.dp))
                    .clickable { onSelect(target) }
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(glyph, color = Color.White, fontSize = 20.sp, lineHeight = 22.sp)
                Text(label, color = Color.White.copy(if (selected) .96f else .7f), fontSize = 10.sp)
            }
        }
    }
}
