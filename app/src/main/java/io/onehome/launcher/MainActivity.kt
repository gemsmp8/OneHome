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

private data class LauncherApp(val title: String, val packageName: String, val className: String, val icon: android.graphics.drawable.Drawable)

class MainActivity : ComponentActivity() {
    private val apps by lazy {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(query, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { LauncherApp(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, it.activityInfo.name, it.loadIcon(packageManager)) }
            .sortedBy { it.title.lowercase() }
    }
    private val widgetHost by lazy { android.appwidget.AppWidgetHost(this, 0x4F4E45) }
    private val widgetManager by lazy { android.appwidget.AppWidgetManager.getInstance(this) }
    private val widgetIds = mutableStateListOf<Int>()
    private lateinit var widgetFlowLauncher: androidx.activity.result.ActivityResultLauncher<Intent>
    private var pendingWidgetId: Int? = null
    private var widgetFlowStage = 0
    private val permissionRefreshVersion = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingWidgetId = savedInstanceState?.getInt("pending_widget_id")?.takeIf { it > 0 }
        widgetFlowStage = savedInstanceState?.getInt("widget_flow_stage") ?: 0
        widgetFlowLauncher = registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
        ) { result -> handleWidgetFlowResult(result.resultCode, result.data) }
        widgetIds.addAll(widgetHost.appWidgetIds.toList())
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        configureSystemBars()
        setContent { HomeScreen(apps, ::launchApp, widgetHost, widgetIds, ::addWidget, ::removeWidget, permissionRefreshVersion.intValue) }
        window.decorView.post { hideSystemBars() }
    }

    override fun onResume() {
        super.onResume()
        permissionRefreshVersion.intValue += 1
    }

    override fun onSaveInstanceState(outState: Bundle) {
        pendingWidgetId?.let { outState.putInt("pending_widget_id", it) }
        outState.putInt("widget_flow_stage", widgetFlowStage)
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
    }

    override fun onStop() {
        widgetHost.stopListening()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    @Suppress("DEPRECATION")
    private fun configureSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            window.decorView.systemUiVisibility = immersiveSystemUiFlags()
        }
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.decorView.windowInsetsController?.let { controller ->
                controller.systemBarsBehavior =
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(android.view.WindowInsets.Type.systemBars())
            }
        } else {
            window.decorView.systemUiVisibility = immersiveSystemUiFlags()
        }
    }

    @Suppress("DEPRECATION")
    private fun immersiveSystemUiFlags(): Int =
        android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

    private fun addWidget() {
        val id = widgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        widgetFlowStage = 0
        try {
            widgetFlowLauncher.launch(
                Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_PICK)
                    .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            )
        } catch (_: android.content.ActivityNotFoundException) {
            widgetHost.deleteAppWidgetId(id)
            pendingWidgetId = null
            Toast.makeText(this, "No widget picker is available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleWidgetFlowResult(resultCode: Int, data: Intent?) {
        val id = pendingWidgetId ?: return
        val returnedId = data?.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id) ?: id
        if (resultCode != RESULT_OK) {
            widgetHost.deleteAppWidgetId(id)
            pendingWidgetId = null
            return
        }

        when (widgetFlowStage) {
            0 -> {
                pendingWidgetId = returnedId
                val info = widgetManager.getAppWidgetInfo(returnedId)
                if (info == null) {
                    cancelPendingWidget()
                    return
                }
                if (widgetManager.bindAppWidgetIdIfAllowed(returnedId, info.provider)) {
                    configureOrFinishWidget(returnedId, info)
                } else {
                    widgetFlowStage = 1
                    widgetFlowLauncher.launch(
                        Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_BIND)
                            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, returnedId)
                            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    )
                }
            }
            1 -> {
                val info = widgetManager.getAppWidgetInfo(returnedId)
                if (info == null) cancelPendingWidget() else configureOrFinishWidget(returnedId, info)
            }
            else -> finishPendingWidget(returnedId)
        }
    }

    private fun configureOrFinishWidget(id: Int, info: android.appwidget.AppWidgetProviderInfo) {
        val configure = info.configure
        if (configure == null) {
            finishPendingWidget(id)
        } else {
            widgetFlowStage = 2
            widgetFlowLauncher.launch(
                Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .setComponent(configure)
                    .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            )
        }
    }

    private fun finishPendingWidget(id: Int) {
        pendingWidgetId = null
        widgetIds.clear()
        widgetIds.addAll(widgetHost.appWidgetIds.toList())
    }

    private fun cancelPendingWidget() {
        pendingWidgetId?.let(widgetHost::deleteAppWidgetId)
        pendingWidgetId = null
    }

    private fun removeWidget(id: Int) {
        widgetHost.deleteAppWidgetId(id)
        widgetIds.remove(id)
    }

    private fun launchApp(app: LauncherApp) {
        try {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(app.packageName, app.className).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(this, "Unable to open ${app.title}", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun HomeScreen(
    apps: List<LauncherApp>,
    onLaunch: (LauncherApp) -> Unit,
    widgetHost: android.appwidget.AppWidgetHost,
    widgetIds: List<Int>,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    permissionRefreshVersion: Int
) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("homeview", android.content.Context.MODE_PRIVATE) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var shelfExpanded by remember { mutableStateOf(false) }
    var allAppsExpanded by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var manageAppsOpen by remember { mutableStateOf(false) }
    var galleryAccess by remember { mutableStateOf(hasGalleryAccess(context)) }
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
        galleryAccess = hasGalleryAccess(context)
        if (galleryAccess) {
            galleryEnabled = true
            preferences.edit().putBoolean("gallery_background_enabled", true).apply()
        }
    }

    fun requestPhotoAccess() {
        photoPermissionLauncher.launch(galleryPermissionNames())
    }

    LaunchedEffect(Unit) {
        galleryAccess = hasGalleryAccess(context)
        if (!preferences.getBoolean("gallery_permission_prompted", false)) {
            preferences.edit().putBoolean("gallery_permission_prompted", true).apply()
            if (!galleryAccess) requestPhotoAccess()
        }
    }

    LaunchedEffect(permissionRefreshVersion) {
        galleryAccess = hasGalleryAccess(context)
    }

    LaunchedEffect(galleryAccess, galleryEnabled) {
        recentPhotos = if (galleryAccess && galleryEnabled) withContext(Dispatchers.IO) { queryRecentPhotos(context) } else emptyList()
        if (photoIndex >= recentPhotos.size) photoIndex = 0
    }

    LaunchedEffect(recentPhotos, photoIndex) {
        val uri = recentPhotos.getOrNull(photoIndex)
        photoBitmap = withContext(Dispatchers.IO) {
            uri?.let { loadPhotoBitmap(context, it) }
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
                                    if (enabled && !hasGalleryAccess(context)) requestPhotoAccess()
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

private val clockFaceNames = listOf("Digital", "Stacked", "Classic analog", "Amber analog", "Date", "Wide digits")

@Composable
private fun ClockFace(face: Int, modifier: Modifier = Modifier, large: Boolean = false) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val calendar = remember(now) { java.util.Calendar.getInstance().apply { timeInMillis = now } }
    val hours24 = calendar.get(java.util.Calendar.HOUR_OF_DAY)
    val hours = calendar.get(java.util.Calendar.HOUR).let { if (it == 0) 12 else it }
    val minutes = calendar.get(java.util.Calendar.MINUTE)
    val hourText = "%02d".format(hours24)
    val minuteText = "%02d".format(minutes)
    val time = "$hourText:$minuteText"

    AnimatedContent(
        targetState = face,
        modifier = modifier,
        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
        label = "clock-face-transition"
    ) { style ->
        when (style) {
            0 -> Text(time, color = Color.White, fontSize = if (large) 76.sp else 22.sp, fontWeight = FontWeight.Light)
            1 -> Column(horizontalAlignment = Alignment.End) {
                Text(hourText, color = Color.White, fontSize = if (large) 92.sp else 42.sp, lineHeight = if (large) 92.sp else 42.sp, fontWeight = FontWeight.Light)
                Text(minuteText, color = Color.White.copy(.78f), fontSize = if (large) 64.sp else 27.sp, lineHeight = if (large) 66.sp else 28.sp)
            }
            4 -> Column(horizontalAlignment = Alignment.End) {
                Text(
                    calendar.getDisplayName(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.SHORT, java.util.Locale.getDefault())?.uppercase().orEmpty(),
                    color = Color.White.copy(.72f),
                    fontSize = if (large) 18.sp else 12.sp
                )
                Text(time, color = Color.White, fontSize = if (large) 52.sp else 26.sp, fontWeight = FontWeight.Light)
                Text(
                    calendar.get(java.util.Calendar.DAY_OF_MONTH).toString(),
                    color = Color.White,
                    fontSize = if (large) 80.sp else 38.sp,
                    lineHeight = if (large) 84.sp else 40.sp,
                    fontWeight = FontWeight.Light
                )
            }
            5 -> Row(verticalAlignment = Alignment.Bottom) {
                Text(hourText, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Light)
                Text(":", color = Color.White.copy(.75f), fontSize = 30.sp)
                Text(minuteText, color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Light)
            }
            else -> Canvas(Modifier.size(if (large) 240.dp else 92.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * .43f
                val hour = hours % 12 + minutes / 60f
                val minute = minutes + calendar.get(java.util.Calendar.SECOND) / 60f
                val hourAngle = Math.toRadians(hour * 30.0 - 90.0)
                val minuteAngle = Math.toRadians(minute * 6.0 - 90.0)
                val accent = if (style == 3) Color(0xFFFFA52E) else Color.White
                drawCircle(accent.copy(if (style == 2) .14f else .08f), radius = radius, center = center)
                repeat(12) { index ->
                    val angle = Math.toRadians(index * 30.0 - 90.0)
                    val inner = radius * .82f
                    val outer = radius * .96f
                    drawLine(
                        accent.copy(if (style == 2) .9f else .68f),
                        Offset(center.x + kotlin.math.cos(angle).toFloat() * inner, center.y + kotlin.math.sin(angle).toFloat() * inner),
                        Offset(center.x + kotlin.math.cos(angle).toFloat() * outer, center.y + kotlin.math.sin(angle).toFloat() * outer),
                        strokeWidth = if (index % 3 == 0) 2.dp.toPx() else 1.dp.toPx()
                    )
                }
                drawLine(Color.White, center, Offset(center.x + kotlin.math.cos(hourAngle).toFloat() * radius * .48f, center.y + kotlin.math.sin(hourAngle).toFloat() * radius * .48f), strokeWidth = 3.dp.toPx())
                drawLine(accent.copy(.9f), center, Offset(center.x + kotlin.math.cos(minuteAngle).toFloat() * radius * .72f, center.y + kotlin.math.sin(minuteAngle).toFloat() * radius * .72f), strokeWidth = 1.8.dp.toPx())
                drawCircle(accent, radius = 3.dp.toPx(), center = center)
            }
        }
    }
}

private fun galleryPermissionNames(): Array<String> = when {
    android.os.Build.VERSION.SDK_INT >= 34 -> arrayOf(
        android.Manifest.permission.READ_MEDIA_IMAGES,
        android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    android.os.Build.VERSION.SDK_INT >= 33 -> arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun hasGalleryAccess(context: android.content.Context): Boolean {
    val permissions = if (android.os.Build.VERSION.SDK_INT >= 34) {
        listOf(android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    } else if (android.os.Build.VERSION.SDK_INT >= 33) {
        listOf(android.Manifest.permission.READ_MEDIA_IMAGES)
    } else {
        listOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    return permissions.any { context.checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }
}

private fun queryRecentPhotos(context: android.content.Context): List<android.net.Uri> {
    if (!hasGalleryAccess(context)) return emptyList()
    val collection = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val idColumn = android.provider.MediaStore.Images.Media._ID
    val dateColumn = android.provider.MediaStore.Images.Media.DATE_ADDED
    val result = mutableListOf<android.net.Uri>()
    context.contentResolver.query(collection, arrayOf(idColumn), null, null, "$dateColumn DESC")?.use { cursor ->
        val idIndex = cursor.getColumnIndexOrThrow(idColumn)
        while (cursor.moveToNext() && result.size < 80) {
            result += android.content.ContentUris.withAppendedId(collection, cursor.getLong(idIndex))
        }
    }
    return result
}

private fun loadPhotoBitmap(context: android.content.Context, uri: android.net.Uri): android.graphics.Bitmap? = try {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }
        android.graphics.BitmapFactory.decodeStream(stream, null, options)
    }
} catch (_: Exception) {
    null
}

@Composable
private fun HomeWidget(
    widgetHost: android.appwidget.AppWidgetHost,
    widgetId: Int,
    onRemove: (Int) -> Unit
) {
    val context = LocalContext.current
    val info = remember(widgetId) { android.appwidget.AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId) }
    if (info != null) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(Color(0x33202A30)).padding(8.dp)
        ) {
            AndroidView(
                factory = { widgetHost.createView(context, widgetId, info) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp)
            )
            Text(
                "Remove widget",
                color = Color.White.copy(.76f),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.End).clickable { onRemove(widgetId) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun AppIcon(app: LauncherApp, onClick: () -> Unit, compact: Boolean = false) {
    Column(
        Modifier.width(if (compact) 62.dp else 82.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        val bitmap = remember(app.packageName) {
            val drawable = app.icon
            val bmp = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        }
        Image(bitmap.asImageBitmap(), app.title, Modifier.size(if (compact) 48.dp else 54.dp).clip(RoundedCornerShape(14.dp)))
        if (!compact) Text(app.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun wallpaperBitmap(): android.graphics.Bitmap {
    val width = 1280
    val height = 1600
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.rgb(24, 37, 44))
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val colors = intArrayOf(android.graphics.Color.rgb(235, 159, 111), android.graphics.Color.rgb(85, 142, 135), android.graphics.Color.rgb(26, 43, 53))
    paint.shader = android.graphics.LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), colors, null, android.graphics.Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    paint.shader = null
    paint.color = android.graphics.Color.argb(115, 255, 227, 183)
    canvas.drawCircle(width * .78f, height * .25f, width * .19f, paint)
    paint.color = android.graphics.Color.argb(95, 220, 233, 217)
    val random = java.util.Random(19)
    repeat(2200) {
        val x = random.nextFloat() * width
        val y = random.nextFloat() * height
        val radius = random.nextFloat() * 2.4f + .3f
        canvas.drawCircle(x, y, radius, paint)
    }
    paint.color = android.graphics.Color.argb(155, 16, 38, 48)
    val ridge = android.graphics.Path().apply {
        moveTo(0f, height * .68f); lineTo(width * .22f, height * .45f); lineTo(width * .44f, height * .63f)
        lineTo(width * .68f, height * .39f); lineTo(width.toFloat(), height * .66f); lineTo(width.toFloat(), height.toFloat())
        lineTo(0f, height.toFloat()); close()
    }
    canvas.drawPath(ridge, paint)
    return bitmap
}