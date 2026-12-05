package io.onehome.launcher

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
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
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        setContent { HomeScreen(apps, ::launchApp) }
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
private fun HomeScreen(apps: List<LauncherApp>, onLaunch: (LauncherApp) -> Unit) {
    val context = LocalContext.current
    val backdrop = rememberLayerBackdrop()
    var selectedTab by remember { mutableIntStateOf(0) }
    val appPage = selectedTab == 1
    val columns = if (android.content.res.Configuration.ORIENTATION_LANDSCAPE == context.resources.configuration.orientation) 7 else 4

    Box(Modifier.fillMaxSize().background(Color(0xFF18252C))) {
        Image(
            bitmap = remember { wallpaperBitmap() }.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(listOf(Color(0x220D1420), Color(0x080D1420), Color(0xA60A1118))))
            }
        )
        Column(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp)
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 26.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(if (appPage) "Your apps" else "Good evening", color = Color.White.copy(.76f), fontSize = 16.sp)
                    Text(if (appPage) "Everything in one place" else "Make yourself at home.", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Medium)
                }
                AndroidView(
                    factory = { TextClock(it).apply { format12Hour = "h:mm"; format24Hour = "HH:mm"; textSize = 20f; setTextColor(android.graphics.Color.WHITE) } },
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            AnimatedContent(
                targetState = appPage,
                label = "home-library-transition",
                transitionSpec = {
                    (slideInVertically(initialOffsetY = { it / 7 }, animationSpec = spring(stiffness = 420f)) + fadeIn(spring(stiffness = 420f))) togetherWith
                        (slideOutVertically(targetOffsetY = { -it / 10 }, animationSpec = spring(stiffness = 420f)) + fadeOut(spring(stiffness = 420f)))
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { library ->
                if (library) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(apps, key = { it.packageName + it.className }) { app -> AppIcon(app, onClick = { onLaunch(app) }) }
                    }
                } else {
                    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp), verticalArrangement = Arrangement.Center) {
                        Text("A place for your day", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)
                        Text("Your favorite apps are one tap away.", color = Color.White.copy(.82f), fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 24.dp)) {
                            apps.take(4).forEach { AppIcon(it, onClick = { onLaunch(it) }, compact = true) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(82.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
        }
        LiquidDock(
            backdrop = backdrop,
            selectedTab = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp)
        )
    }
}

@Composable
private fun LiquidDock(backdrop: com.kyant.backdrop.Backdrop, selectedTab: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val position = remember { Animatable(selectedTab.toFloat()) }
    var pressed by remember { mutableStateOf(false) }
    var highlightOffset by remember { mutableStateOf(Offset.Zero) }
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = .48f, stiffness = 520f),
        label = "liquid-lens-pressure"
    )
    val tabsBackdrop = rememberLayerBackdrop()

    LaunchedEffect(selectedTab) {
        if (!pressed && abs(position.value - selectedTab) > .001f) {
            position.animateTo(selectedTab.toFloat(), spring(dampingRatio = .62f, stiffness = 390f))
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp).height(76.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { RoundedCornerShape(38.dp) },
                effects = {
                    vibrancy()
                    blur(7.dp.toPx())
                    lens(24.dp.toPx(), 34.dp.toPx(), depthEffect = true, chromaticAberration = true)
                },
                highlight = { Highlight.Default.copy(alpha = .8f) },
                shadow = { Shadow(alpha = .3f) },
                innerShadow = { InnerShadow(radius = 7.dp, alpha = .3f) },
                onDrawSurface = { drawRect(Color(0x24FFFFFF)) }
            )
            .pointerInput(Unit) {
                val tabWidthPx = size.width / 2f
                detectDragGestures(
                    onDragStart = { point ->
                        pressed = true
                        highlightOffset = point
                    },
                    onDragEnd = {
                        pressed = false
                        val target = position.value.roundToInt().coerceIn(0, 1)
                        scope.launch {
                            position.animateTo(target.toFloat(), spring(dampingRatio = .46f, stiffness = 360f))
                            onSelect(target)
                        }
                    },
                    onDragCancel = {
                        pressed = false
                        scope.launch { position.animateTo(selectedTab.toFloat(), spring(dampingRatio = .55f, stiffness = 380f)) }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        highlightOffset = change.position
                        scope.launch {
                            position.snapTo((position.value + dragAmount.x / tabWidthPx).coerceIn(0f, 1f))
                        }
                    }
                )
            }
            .drawWithContent {
                drawContent()
                if (pressed) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = .22f * pressProgress), Color.Transparent),
                            center = highlightOffset,
                            radius = size.minDimension * 1.15f
                        ),
                        radius = size.minDimension * 1.15f,
                        center = highlightOffset
                    )
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val tabWidth = maxWidth / 2

        // This captured tab layer lets the moving lens refract the dock controls and wallpaper together.
        Row(
            Modifier.fillMaxSize().alpha(0f).layerBackdrop(tabsBackdrop)
                .graphicsLayer { colorFilter = ColorFilter.tint(Color.White) }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedCornerShape(34.dp) },
                    effects = {
                        vibrancy()
                        blur(8.dp.toPx())
                        lens(24.dp.toPx() * pressProgress, 24.dp.toPx() * pressProgress)
                    },
                    highlight = { Highlight.Default.copy(alpha = pressProgress) },
                    onDrawSurface = { drawRect(Color(0x24FFFFFF)) }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("⌂" to "Home", "▦" to "Library").forEach { (glyph, label) ->
                Column(
                    Modifier.weight(1f).height(68.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(glyph, color = Color.White, fontSize = 24.sp, lineHeight = 24.sp)
                    Text(label, color = Color.White, fontSize = 10.sp, maxLines = 1)
                }
            }
        }

        Box(
            Modifier.offset { IntOffset((tabWidth.toPx() * position.value).roundToInt(), 0) }
                .width(tabWidth).height(68.dp).padding(horizontal = 4.dp)
                .graphicsLayer {
                    val velocity = position.velocity.coerceIn(-1.5f, 1.5f)
                    val pressScale = 1f + .08f * pressProgress
                    scaleX = pressScale * (1f + abs(velocity) * .035f)
                    scaleY = pressScale * (1f - abs(velocity) * .018f)
                }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { RoundedCornerShape(34.dp) },
                    effects = {
                        lens(
                            (10.dp.toPx() + 14.dp.toPx() * pressProgress),
                            (14.dp.toPx() + 18.dp.toPx() * pressProgress),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = .78f + .2f * pressProgress) },
                    shadow = { Shadow(alpha = .3f) },
                    innerShadow = { InnerShadow(radius = 6.dp, alpha = .3f) },
                    onDrawSurface = {
                        drawRect(Color.White.copy(alpha = .10f + .12f * pressProgress))
                    }
                )
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = .5f), Color.Transparent),
                            start = Offset(size.width * .28f, 0f),
                            end = Offset(size.width * .78f, size.height)
                        ),
                        alpha = .45f + .45f * pressProgress
                    )
                }
        )

        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("⌂" to "Home", "▦" to "Library").forEachIndexed { index, (glyph, label) ->
                Column(
                    Modifier.weight(1f).height(68.dp).clickable {
                        scope.launch {
                            position.animateTo(index.toFloat(), spring(dampingRatio = .5f, stiffness = 380f))
                            onSelect(index)
                        }
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(glyph, color = Color.White, fontSize = 24.sp, lineHeight = 24.sp)
                    Text(label, color = Color.White.copy(if (selectedTab == index) .98f else .7f), fontSize = 10.sp, maxLines = 1)
                }
            }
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