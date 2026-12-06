package io.onehome.launcher
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
internal val clockFaceNames = listOf("Digital", "Stacked", "Classic analog", "Amber analog", "Date", "Wide digits")

@Composable
internal fun ClockFace(face: Int, modifier: Modifier = Modifier, large: Boolean = false) {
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

