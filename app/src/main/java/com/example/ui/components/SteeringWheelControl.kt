package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sign

/**
 * High-precision rotatable leather-wrapped steering wheel control with smooth
 * spring self-centering, multi-touch pointer isolation, and center/lock haptic ticks.
 */
@Composable
fun SteeringWheelControl(
    onSteerChanged: (Float) -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    wheelSize: Dp = 152.dp
) {
    val maxVisualDeg = 148f
    var wheelAngleDeg by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val currentOnSteer by rememberUpdatedState(onSteerChanged)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    // Spring self-centering when finger released
    LaunchedEffect(isDragging) {
        if (!isDragging) {
            while (abs(wheelAngleDeg) > 0.4f) {
                wheelAngleDeg *= 0.80f
                if (abs(wheelAngleDeg) < 0.8f) wheelAngleDeg = 0f
                currentOnSteer((wheelAngleDeg / maxVisualDeg).coerceIn(-1f, 1f))
                delay(16L)
            }
            wheelAngleDeg = 0f
            currentOnSteer(0f)
        }
    }

    Box(
        modifier = modifier
            .size(wheelSize)
            .testTag("steering_wheel_control")
            .semantics { contentDescription = "Steering wheel control, drag to steer left or right" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDragging = true
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    var prevAngle = atan2(down.position.y - cy, down.position.x - cx) * (180f / PI.toFloat())
                    var prevZone = 0

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            break
                        }
                        val curAngle = atan2(change.position.y - cy, change.position.x - cx) * (180f / PI.toFloat())
                        var delta = curAngle - prevAngle
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        prevAngle = curAngle

                        wheelAngleDeg = (wheelAngleDeg + delta).coerceIn(-maxVisualDeg, maxVisualDeg)
                        val norm = (wheelAngleDeg / maxVisualDeg).coerceIn(-1f, 1f)
                        currentOnSteer(norm)

                        val zone = when {
                            abs(wheelAngleDeg) < 6f -> 0
                            abs(wheelAngleDeg) >= maxVisualDeg - 4f -> sign(wheelAngleDeg).toInt() * 2
                            else -> sign(wheelAngleDeg).toInt()
                        }
                        if (currentHaptics && zone != prevZone && (zone == 0 || abs(zone) == 2)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        prevZone = zone
                        change.consume()
                    }
                    isDragging = false
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val radius = (w.coerceAtMost(h) * 0.42f)
            val rimThickness = radius * 0.25f

            // Subtle outer shadow ring for legibility against bright terrain
            drawCircle(
                color = Color.Black.copy(alpha = 0.42f),
                radius = radius + rimThickness * 0.55f,
                center = Offset(cx, cy)
            )

            rotate(degrees = wheelAngleDeg, pivot = Offset(cx, cy)) {
                // Brushed aluminum 3-spoke core
                for (angle in listOf(0f, 180f, 90f)) {
                    rotate(degrees = angle, pivot = Offset(cx, cy)) {
                        drawLine(
                            brush = Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF475569))),
                            start = Offset(cx, cy),
                            end = Offset(cx + radius * 0.92f, cy),
                            strokeWidth = radius * (if (angle == 90f) 0.22f else 0.18f),
                            cap = StrokeCap.Butt
                        )
                    }
                }

                // Leather outer rim
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color(0xFF1F2730),
                            Color(0xFF334155),
                            Color(0xFF161C22),
                            Color(0xFF2B3644),
                            Color(0xFF1F2730)
                        )
                    ),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = rimThickness)
                )

                // Grippy inner highlight arc
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = radius - rimThickness * 0.35f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2f)
                )

                // Iconic Motorsport Marigold 12-o'clock Center Stripe!
                drawArc(
                    color = Color(0xFFF59E0B),
                    startAngle = -96f,
                    sweepAngle = 12f,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = rimThickness * 1.02f, cap = StrokeCap.Butt)
                )

                // Center horn boss
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF334155), Color(0xFF151B22)),
                        center = Offset(cx - radius * 0.08f, cy - radius * 0.08f),
                        radius = radius * 0.42f
                    ),
                    radius = radius * 0.36f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFFF59E0B).copy(alpha = 0.7f),
                    radius = radius * 0.36f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5f)
                )

                // Tiny Himalayan peak emblem inside horn hub
                drawLine(
                    color = Color(0xFFF4F1EA),
                    start = Offset(cx - radius * 0.18f, cy + radius * 0.08f),
                    end = Offset(cx, cy - radius * 0.14f),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFF4F1EA),
                    start = Offset(cx, cy - radius * 0.14f),
                    end = Offset(cx + radius * 0.18f, cy + radius * 0.08f),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
