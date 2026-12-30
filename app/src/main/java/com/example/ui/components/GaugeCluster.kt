package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DriveTrainMode
import com.example.data.SurfaceType
import com.example.engine.HudSnapshot
import com.example.ui.theme.AlpineTeal
import com.example.ui.theme.AsphaltChip
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.GrassChip
import com.example.ui.theme.GravelChip
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.MudChip
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RhododendronCrimson
import com.example.ui.theme.WaterChip

@Composable
fun GaugeClusterHud(
    hud: HudSnapshot,
    supportsFourWd: Boolean,
    isManual: Boolean,
    onToggleDriveTrain: () -> Unit,
    onShiftDown: () -> Unit,
    onShiftUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColor = when (hud.surface) {
        SurfaceType.ASPHALT -> AsphaltChip
        SurfaceType.GRAVEL -> GravelChip
        SurfaceType.MUD -> MudChip
        SurfaceType.GRASS -> GrassChip
        SurfaceType.BRIDGE_PLANKS -> GravelChip
        SurfaceType.WATER_SPLASH -> WaterChip
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianVoid.copy(alpha = 0.78f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mini RPM Tach Arc + Speed Digits
        Box(
            modifier = Modifier.size(68.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = 6.dp.toPx()
                val pad = stroke * 0.6f
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                val rpmRatio = (hud.rpm.toFloat() / hud.maxRpm.coerceAtLeast(1)).coerceIn(0f, 1f)
                val sweepColor = when {
                    hud.rpmFlash -> RhododendronCrimson
                    rpmRatio > 0.76f -> MarigoldAmber
                    else -> AlpineTeal
                }
                drawArc(
                    color = sweepColor,
                    startAngle = 135f,
                    sweepAngle = 270f * rpmRatio,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = hud.speedKmh.toString(),
                    color = if (hud.rpmFlash) RhododendronCrimson else ChalkWhite,
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 24.sp
                )
                Text(
                    text = "KM/H",
                    color = MistGray,
                    fontFamily = JetBrainsMono,
                    fontSize = 8.sp
                )
            }
        }

        // Gear, Drivetrain 4x4 toggle, Surface pill
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Gear badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (hud.gearLabel == "R") RhododendronCrimson else MarigoldAmber)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = hud.gearLabel,
                        color = ObsidianVoid,
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }

                // 2H / 4H / 4L clickable pill
                if (supportsFourWd) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (hud.driveTrain == DriveTrainMode.TWO_HI) Color.White.copy(alpha = 0.12f)
                                else AlpineTeal.copy(alpha = 0.30f)
                            )
                            .border(
                                1.dp,
                                if (hud.driveTrain == DriveTrainMode.TWO_HI) Color.White.copy(alpha = 0.2f) else AlpineTeal,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable(onClick = onToggleDriveTrain)
                            .testTag("drivetrain_toggle")
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = hud.driveTrain.label,
                            color = ChalkWhite,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Surface + Altitude readout
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(surfaceColor.copy(alpha = 0.85f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = hud.surface.label.uppercase(),
                        color = ChalkWhite,
                        fontFamily = JetBrainsMono,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${hud.elevationM}m",
                    color = MistGray,
                    fontFamily = JetBrainsMono,
                    fontSize = 9.sp
                )
            }

            // Manual Shift Buttons when Manual Transmission active
            if (isManual) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable(onClick = onShiftDown)
                            .testTag("shift_down_btn")
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("−", color = ChalkWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MarigoldAmber.copy(alpha = 0.25f))
                            .clickable(onClick = onShiftUp)
                            .testTag("shift_up_btn")
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("+", color = MarigoldAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
