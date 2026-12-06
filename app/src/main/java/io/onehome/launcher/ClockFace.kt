package io.onehome.launcher

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal val clockFaceNames = listOf(
    "Digital", "Stacked", "Classic analog", "Amber analog", "Date", "Wide digits",
    "Photos", "Portrait", "Weather", "Calendar", "Modular", "Artistic"
)

@Composable
internal fun ClockFace(face: Int, modifier: Modifier = Modifier, large: Boolean = false) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1_000) } }
    val calendar = remember(now) { Calendar.getInstance().apply { timeInMillis = now } }
    val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
    val hours = calendar.get(Calendar.HOUR).let { if (it == 0) 12 else it }
    val minutes = calendar.get(Calendar.MINUTE)
    val hourText = "%02d".format(hour24)
    val minuteText = "%02d".format(minutes)
    val date = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(now))
    AnimatedContent(
        targetState = face,
        modifier = modifier,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "homeview-face"
    ) { style ->
        when (style) {
            1 -> Column(horizontalAlignment = Alignment.End) {
                Text(hourText, color = Color.White, fontSize = if (large) 100.sp else 44.sp, lineHeight = if (large) 92.sp else 42.sp, fontWeight = FontWeight.ExtraLight)
                Text(minuteText, color = Color.White.copy(.78f), fontSize = if (large) 74.sp else 30.sp, lineHeight = if (large) 72.sp else 30.sp, fontWeight = FontWeight.Light)
                if (large) Text(date.uppercase(), color = Color.White.copy(.78f), fontSize = 12.sp, letterSpacing = 2.sp)
            }
            2, 3 -> AnalogFace(calendar, if (style == 3) Color(0xFFFFB44D) else Color.White, large)
            4, 9 -> Column(horizontalAlignment = Alignment.Start) {
                Text(date.uppercase(), color = Color.White.copy(.72f), fontSize = if (large) 13.sp else 10.sp, letterSpacing = 1.5.sp)
                Text(calendar.get(Calendar.DAY_OF_MONTH).toString(), color = Color.White, fontSize = if (large) 112.sp else 46.sp, lineHeight = if (large) 106.sp else 46.sp, fontWeight = FontWeight.ExtraLight)
                Text("${SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(now))}  ·  ${calendar.get(Calendar.YEAR)}", color = Color.White.copy(.86f), fontSize = if (large) 18.sp else 12.sp)
                if (style == 9) Text("No upcoming events", color = Color.White.copy(.7f), fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp))
            }
            5 -> Row(verticalAlignment = Alignment.Bottom) {
                Text(hourText, color = Color.White, fontSize = if (large) 94.sp else 36.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-4).sp)
                Text(":", color = Color.White.copy(.7f), fontSize = if (large) 72.sp else 30.sp)
                Text(minuteText, color = Color.White, fontSize = if (large) 70.sp else 29.sp, fontWeight = FontWeight.Light)
            }
            6 -> Column(horizontalAlignment = Alignment.Start) {
                Text(hourText + ":" + minuteText, color = Color.White, fontSize = if (large) 78.sp else 32.sp, fontWeight = FontWeight.Light)
                Text(date, color = Color.White.copy(.75f), fontSize = if (large) 15.sp else 11.sp)
            }
            7 -> Box {
                Text(hourText + ":" + minuteText, color = Color.White.copy(.30f), fontSize = if (large) 104.sp else 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-6).sp)
                Column(Modifier.align(Alignment.BottomCenter).padding(bottom = if (large) 8.dp else 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(date.uppercase(), color = Color.White, fontSize = if (large) 13.sp else 9.sp, letterSpacing = 2.sp)
                }
            }
            8 -> Column(horizontalAlignment = Alignment.Start) {
                Text("WEATHER", color = Color.White.copy(.72f), fontSize = 12.sp, letterSpacing = 2.sp)
                Text("Add a weather widget", color = Color.White, fontSize = if (large) 26.sp else 15.sp, fontWeight = FontWeight.Light)
                Text("Live conditions appear here when a provider is added.", color = Color.White.copy(.76f), fontSize = if (large) 13.sp else 10.sp)
            }
            10 -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("⌁", color = Color(0xFFFFD1E8), fontSize = if (large) 90.sp else 38.sp)
                Column { Text(hourText + ":" + minuteText, color = Color.White, fontSize = if (large) 58.sp else 30.sp, fontWeight = FontWeight.Thin); Text("Widgets below", color = Color.White.copy(.72f), fontSize = 13.sp) }
            }
            else -> Column(horizontalAlignment = Alignment.Start) {
                if (large) Text(date.uppercase(), color = Color.White.copy(.74f), fontSize = 13.sp, letterSpacing = 1.8.sp)
                Text(hourText + ":" + minuteText, color = Color.White, fontSize = if (large) 78.sp else 22.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-2).sp)
                if (large) Text("A moment at home", color = Color.White.copy(.76f), fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun AnalogFace(calendar: Calendar, accent: Color, large: Boolean) {
    val faceSize = if (large) 250.dp else 96.dp
    val hours = calendar.get(Calendar.HOUR) + calendar.get(Calendar.MINUTE) / 60f
    val minutes = calendar.get(Calendar.MINUTE) + calendar.get(Calendar.SECOND) / 60f
    Canvas(Modifier.size(faceSize)) {
        val canvasSize = this.size
        val c = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
        val r = canvasSize.minDimension * .43f
        repeat(60) { i ->
            val a = Math.toRadians(i * 6.0 - 90.0)
            val major = i % 5 == 0
            val inner = r * if (major) .83f else .91f
            drawLine(accent.copy(if (major) .95f else .5f), Offset(c.x + kotlin.math.cos(a).toFloat() * inner, c.y + kotlin.math.sin(a).toFloat() * inner), Offset(c.x + kotlin.math.cos(a).toFloat() * r, c.y + kotlin.math.sin(a).toFloat() * r), strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx())
        }
        fun hand(value: Float, turn: Float, length: Float, color: Color, width: Float) {
            val a = Math.toRadians(value * turn - 90.0)
            drawLine(color, c, Offset(c.x + kotlin.math.cos(a).toFloat() * r * length, c.y + kotlin.math.sin(a).toFloat() * r * length), width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        hand(hours, 30f, .48f, Color.White, 4.dp.toPx())
        hand(minutes, 6f, .72f, accent, 2.5.dp.toPx())
        drawCircle(accent, if (large) 4.dp.toPx() else 2.dp.toPx(), c)
    }
}

