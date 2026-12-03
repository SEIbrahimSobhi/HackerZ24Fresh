package com.example.hackerz24.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Shows a small animated green tick whenever a session is captured
 * automatically. No button and no user interaction are required.
 */
@Composable
fun CaptureBadge(
    pulse: Long,
    label: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(pulse) {
        if (pulse <= 0L) return@LaunchedEffect
        visible = true
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(420))
        delay(2_200)
        visible = false
        onDismiss()
    }

    AnimatedVisibility(
        modifier = modifier,
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(),
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
            tonalElevation = 3.dp,
            shadowElevation = 3.dp,
            modifier = Modifier.clip(RoundedCornerShape(50)),
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = MaterialTheme.colorScheme.primary
                androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
                    val radius = size.minDimension / 2f
                    drawCircle(color = color.copy(alpha = 0.18f), radius = radius)
                    drawCircle(
                        color = color,
                        radius = radius,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    val p = progress.value.coerceIn(0f, 1f)
                    clipRect(right = size.width * p) {
                        val tick = Path().apply {
                            moveTo(size.width * 0.28f, size.height * 0.53f)
                            lineTo(size.width * 0.45f, size.height * 0.68f)
                            lineTo(size.width * 0.74f, size.height * 0.32f)
                        }
                        drawPath(
                            path = tick,
                            color = color,
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = label.ifBlank { "تم سحب الجلسة تلقائيًا" },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

/** Small legend dot used in the Chrome-style tab grid. */
@Composable
fun GroupDot(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.size(8.dp)) {
        drawCircle(color = color)
    }
}
