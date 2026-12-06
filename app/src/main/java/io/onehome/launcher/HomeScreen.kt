package io.onehome.launcher

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.AlertDialog
import androidx.compose.material.Checkbox
import androidx.compose.material.Switch
import androidx.compose.material.TextButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.TextClock
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun HomeScreen(
    apps: List<LauncherApp>,
    onLaunch: (LauncherApp) -> Unit,
    widgetHost: android.appwidget.AppWidgetHost,
    widgetIds: List<Int>,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    permissionRefreshVersion: Int
) {
    val context = LocalContext.current
    val galleryRepository = remember { GalleryRepository(context) }
    val preferences = remember { context.getSharedPreferences("homeview", android.content.Context.MODE_PRIVATE) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var shelfExpanded by remember { mutableStateOf(false) }
    var allAppsExpanded by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var manageAppsOpen by remember { mutableStateOf(false) }
    var galleryAccess by remember { mutableStateOf(galleryRepository.hasAccess()) }
    var galleryEnabled by remember { mutableStateOf(preferences.getBoolean("gallery_background_enabled", true)) }
    var recentPhotos by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var photoIndex by remember { mutableIntStateOf(0) }
    var photoBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var clockFace by remember { mutableIntStateOf(preferences.getInt("clock_face", 0).coerceIn(0, clockFaceNames.lastIndex)) }
    var pinnedPackages by remember {
        val stored = preferences.getString("pinned_packages", null)
        mutableStateOf(stored?.split('|')?.filter(String::isNotBlank)?.toSet() ?: apps.take(8).map { it.packageName }.toSet())
    }

    fun cycleClockFace() {
        clockFace = (clockFace + 1) % clockFaceNames.size
        preferences.edit().putInt("clock_face", clockFace).apply()
    }

    val photoPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) {
        galleryAccess = galleryRepository.hasAccess()
        if (galleryAccess) {
            galleryEnabled = true
            preferences.edit().putBoolean("gallery_background_enabled", true).apply()
        }
    }

    fun requestPhotoAccess() {
        photoPermissionLauncher.launch(galleryRepository.permissionNames())
    }

    LaunchedEffect(Unit) {
        galleryAccess = galleryRepository.hasAccess()
        if (!preferences.getBoolean("gallery_permission_prompted", false)) {
            preferences.edit().putBoolean("gallery_permission_prompted", true).apply()
            if (!galleryAccess) requestPhotoAccess()
        }
    }

    LaunchedEffect(permissionRefreshVersion) {
        galleryAccess = galleryRepository.hasAccess()
    }

    LaunchedEffect(galleryAccess, galleryEnabled) {
        recentPhotos = if (galleryAccess && galleryEnabled) withContext(Dispatchers.IO) { galleryRepository.recentPhotos() } else emptyList()
        if (photoIndex >= recentPhotos.size) photoIndex = 0
    }

    LaunchedEffect(recentPhotos, photoIndex) {
        val uri = recentPhotos.getOrNull(photoIndex)
        photoBitmap = withContext(Dispatchers.IO) {
            uri?.let { galleryRepository.loadPhoto(it) }
        }
    }

    var dragDistance by remember { mutableFloatStateOf(0f) }
    val wallpaper = remember { wallpaperBitmap().asImageBitmap() }
    val backgroundBitmap = photoBitmap?.asImageBitmap() ?: wallpaper

    Box(
        Modifier.fillMaxSize()
            .background(Color(0xFF18252C))
            .pointerInput(shelfExpanded, allAppsExpanded, settingsOpen, manageAppsOpen) {
                detectVerticalDragGestures(
                    onDragStart = { dragDistance = 0f },
                    onVerticalDrag = { change, amount ->
                        dragDistance += amount
                        change.consume()
                    },
                    onDragEnd = {
                        val threshold = 56.dp.toPx()
                        if (dragDistance < -threshold && !settingsOpen && !manageAppsOpen) {
                            if (allAppsExpanded) allAppsExpanded = false else shelfExpanded = true
                        } else if (dragDistance > threshold) {
                            if (allAppsExpanded) allAppsExpanded = false else shelfExpanded = false
                        }
                    }
                )
            }
    ) {
        Image(
            bitmap = backgroundBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(listOf(Color(0x220D1420), Color(0x080D1420), Color(0xA60A1118))))
            }
        )

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp)
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 26.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(if (allAppsExpanded) "Your apps" else "Good evening", color = Color.White.copy(.76f), fontSize = 16.sp)
                    Text(
                        if (allAppsExpanded) "Everything in one place" else "Make yourself at home.",
                        color = Color.White,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    "⚙",
                    color = Color.White,
                    fontSize = 22.sp,
                    modifier = Modifier.clickable { settingsOpen = true }.padding(top = 5.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            if (allAppsExpanded) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (android.content.res.Configuration.ORIENTATION_LANDSCAPE == context.resources.configuration.orientation) 7 else 4),
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(apps, key = { it.packageName + it.className }) { app ->
                        AppIcon(app, onClick = { allAppsExpanded = false; onLaunch(app) })
                    }
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column {
                            Text("A place for your day", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)
                            Text("Your favorite apps are one tap away.", color = Color.White.copy(.82f), fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
                            ClockFace(
                                clockFace,
                                Modifier.align(Alignment.CenterHorizontally)
                                    .clickable(onClick = ::cycleClockFace)
                                    .padding(vertical = 18.dp),
                                large = true
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
                                apps.filter { it.packageName in pinnedPackages }.take(4).forEach {
                                    AppIcon(it, onClick = { onLaunch(it) }, compact = true)
                                }
                            }
                        }
                    }
                    items(widgetIds, key = { "widget-$it" }) { widgetId ->
                        HomeWidget(widgetHost, widgetId, onRemoveWidget)
                    }
                    item {
                        Text(
                            "＋ Add widget",
                            color = Color.White,
                            fontSize = 15.sp,
                            modifier = Modifier.clickable(onClick = onAddWidget).padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Text(
            if (shelfExpanded) "Swipe down to close" else "Swipe up for apps",
            color = Color.White.copy(.82f),
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp)
                .clickable { shelfExpanded = !shelfExpanded }
        )

        AnimatedVisibility(
            visible = shelfExpanded && !allAppsExpanded,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            enter = slideInVertically(animationSpec = tween(320)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(animationSpec = tween(260)) { it } + fadeOut(tween(180))
        ) {
            Column(
                Modifier.fillMaxWidth().background(Color(0xE8202A30), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .padding(horizontal = 22.dp, vertical = 18.dp)
            ) {
                Text("Your apps", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(apps.filter { it.packageName in pinnedPackages }.take(8), key = { it.packageName + it.className }) { app ->
                        AppIcon(app, onClick = { shelfExpanded = false; onLaunch(app) })
                    }
                }
                Text(
                    "All apps  →",
                    color = Color.White,
                    fontSize = 15.sp,
                    modifier = Modifier.align(Alignment.End).clickable {
                        shelfExpanded = false
                        allAppsExpanded = true
                    }.padding(top = 10.dp, bottom = 4.dp)
                )
            }
        }

        if (settingsOpen) {
            AlertDialog(
                onDismissRequest = { settingsOpen = false },
                title = { Text("HomeView settings") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Gallery photo background", modifier = Modifier.weight(1f))
                            Switch(
                                checked = galleryEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && !galleryRepository.hasAccess()) requestPhotoAccess()
                                    else {
                                        galleryEnabled = enabled
                                        preferences.edit().putBoolean("gallery_background_enabled", enabled).apply()
                                    }
                                }
                            )
                        }
                        Text(
                            if (galleryAccess) "Change background photo" else "Grant gallery access",
                            modifier = Modifier.clickable {
                                if (!galleryAccess) requestPhotoAccess()
                                else if (recentPhotos.isNotEmpty()) {
                                    photoIndex = (photoIndex + 1) % recentPhotos.size
                                }
                            }.padding(vertical = 6.dp)
                        )
                        Text(
                            "Clock face: ${clockFaceNames[clockFace]}  ·  Tap to change",
                            modifier = Modifier.clickable {
                                clockFace = (clockFace + 1) % clockFaceNames.size
                                preferences.edit().putInt("clock_face", clockFace).apply()
                            }.padding(vertical = 6.dp)
                        )
                        Text(
                            "Choose apps for swipe shelf",
                            modifier = Modifier.clickable { settingsOpen = false; manageAppsOpen = true }.padding(vertical = 6.dp)
                        )
                        Text(
                            "Add Android widget",
                            modifier = Modifier.clickable {
                                settingsOpen = false
                                onAddWidget()
                            }.padding(vertical = 6.dp)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { settingsOpen = false }) { Text("Done") }
                }
            )
        }

        if (manageAppsOpen) {
            AlertDialog(
                onDismissRequest = { manageAppsOpen = false },
                title = { Text("Swipe shelf apps") },
                text = {
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(apps, key = { it.packageName + it.className }) { app ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    val updated = pinnedPackages.toMutableSet()
                                    if (app.packageName in updated) updated.remove(app.packageName) else updated.add(app.packageName)
                                    pinnedPackages = updated
                                    preferences.edit().putString("pinned_packages", updated.joinToString("|")).apply()
                                }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = app.packageName in pinnedPackages, onCheckedChange = null)
                                Text(app.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { manageAppsOpen = false }) { Text("Done") } }
            )
        }
    }
}

