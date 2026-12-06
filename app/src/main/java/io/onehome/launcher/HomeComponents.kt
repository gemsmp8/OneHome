package io.onehome.launcher
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
@Composable
internal fun HomeWidget(
    widgetHost: android.appwidget.AppWidgetHost,
    widgetId: Int,
    onRemove: (Int) -> Unit
) {
    val context = LocalContext.current
    val info = remember(widgetId) { android.appwidget.AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId) }
    if (info != null) {
        Column(
            Modifier.fillMaxWidth()
        ) {
            AndroidView(
                factory = {
                    widgetHost.createView(context, widgetId, info).apply {
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    }
                },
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
internal fun AppIcon(app: LauncherApp, onClick: () -> Unit, compact: Boolean = false) {
    Column(
        Modifier.width(if (compact) 76.dp else 82.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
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
        Text(app.title, color = Color.White, fontSize = if (compact) 10.sp else 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal fun wallpaperBitmap(): android.graphics.Bitmap {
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

