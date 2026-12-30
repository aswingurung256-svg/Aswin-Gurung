package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlpineTeal
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RhododendronCrimson

@Composable
fun PedalControlCluster(
    onThrottleChanged: (Float) -> Unit,
    onBrakeChanged: (Float) -> Unit,
    onHandbrakeChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Handbrake lever button
        HandbrakeButton(onHandbrakeChanged = onHandbrakeChanged)
        // Brake / Reverse pedal
        ProgressivePedal(
            label = "BRK",
            subLabel = "REV",
            accentColor = RhododendronCrimson,
            widthDp = 56,
            heightDp = 96,
            tag = "brake_pedal",
            desc = "Brake and reverse pedal",
            onLevelChanged = onBrakeChanged
        )
        // Tall Gas / Throttle pedal
        ProgressivePedal(
            label = "GAS",
            subLabel = "THR",
            accentColor = MarigoldAmber,
            widthDp = 64,
            heightDp = 126,
            tag = "gas_pedal",
            desc = "Accelerator gas pedal",
            onLevelChanged = onThrottleChanged
        )
    }
}

@Composable
private fun ProgressivePedal(
    label: String,
    subLabel: String,
    accentColor: Color,
    widthDp: Int,
    heightDp: Int,
    tag: String,
    desc: String,
    onLevelChanged: (Float) -> Unit
) {
    var pressure by remember { mutableFloatStateOf(0f) }
    val currentCb by rememberUpdatedState(onLevelChanged)
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(heightDp.dp)
            .testTag(tag)
            .semantics { contentDescription = desc }
            .clip(shape)
            .background(ObsidianVoid.copy(alpha = 0.78f))
            .border(
                width = if (pressure > 0.05f) 2.dp else 1.dp,
                color = if (pressure > 0.05f) accentColor else Color.White.copy(alpha = 0.22f),
                shape = shape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    fun updateFromY(y: Float) {
                        val p = (1f - (y / h)).coerceIn(0.35f, 1f)
                        pressure = p
                        currentCb(p)
                    }
                    updateFromY(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        updateFromY(change.position.y)
                        change.consume()
                    }
                    pressure = 0f
                    currentCb(0f)
                }
            }
    ) {
        // Active pressure fill from bottom
        if (pressure > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height((heightDp * pressure).dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(accentColor.copy(alpha = 0.65f), accentColor.copy(alpha = 0.30f))
                        )
                    )
            )
        }
        // Metal pedal grip ribs
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = if (pressure > 0.05f) 0.5f else 0.16f))
                )
            }
            Text(
                text = label,
                color = ChalkWhite,
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Text(
                text = subLabel,
                color = MistGray,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun HandbrakeButton(onHandbrakeChanged: (Boolean) -> Unit) {
    var active by remember { mutableStateOf(false) }
    val currentCb by rememberUpdatedState(onHandbrakeChanged)
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .width(52.dp)
            .height(64.dp)
            .testTag("handbrake_button")
            .semantics { contentDescription = "Handbrake drift button" }
            .clip(shape)
            .background(if (active) AlpineTeal.copy(alpha = 0.48f) else ObsidianVoid.copy(alpha = 0.72f))
            .border(1.5.dp, if (active) AlpineTeal else Color.White.copy(alpha = 0.22f), shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    currentCb(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                    }
                    active = false
                    currentCb(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "P",
                color = if (active) ChalkWhite else AlpineTeal,
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
            Text(
                text = "DRIFT",
                color = MistGray,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ArrowSteeringControls(
    onSteerChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var leftDown by remember { mutableStateOf(false) }
    var rightDown by remember { mutableStateOf(false) }
    val currentCb by rememberUpdatedState(onSteerChanged)

    fun emit() {
        val v = (if (rightDown) 1f else 0f) - (if (leftDown) 1f else 0f)
        currentCb(v)
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SteerArrowPad(
            isLeft = true,
            pressed = leftDown,
            tag = "steer_left_button"
        ) { down -> leftDown = down; emit() }

        SteerArrowPad(
            isLeft = false,
            pressed = rightDown,
            tag = "steer_right_button"
        ) { down -> rightDown = down; emit() }
    }
}

@Composable
private fun SteerArrowPad(
    isLeft: Boolean,
    pressed: Boolean,
    tag: String,
    onPressed: (Boolean) -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val currentCb by rememberUpdatedState(onPressed)
    Box(
        modifier = Modifier
            .width(72.dp)
            .height(72.dp)
            .testTag(tag)
            .semantics { contentDescription = if (isLeft) "Steer left" else "Steer right" }
            .clip(shape)
            .background(if (pressed) MarigoldAmber.copy(alpha = 0.45f) else ObsidianVoid.copy(alpha = 0.78f))
            .border(1.5.dp, if (pressed) MarigoldAmber else Color.White.copy(alpha = 0.25f), shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    currentCb(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                    }
                    currentCb(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isLeft) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = ChalkWhite,
            modifier = Modifier.width(38.dp).height(38.dp)
        )
    }
}
