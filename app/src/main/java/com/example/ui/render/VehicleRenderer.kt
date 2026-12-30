package com.example.ui.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.BumperType
import com.example.data.ExhaustStage
import com.example.data.LiveryStyle
import com.example.data.RoofSetup
import com.example.data.VehicleId
import com.example.data.VehicleModConfig
import kotlin.math.abs

/**
 * Shared high-craft vector vehicle renderer ensuring every garage modification
 * (paint, livery, lift kit, tires, bullbar, roof rack/tarp, snorkel, LED bar, exhaust)
 * is faithfully rendered in Garage Side Preview, Chase 3D Rear View, and Open World Top-Down View.
 */
object VehicleRenderer {

    private fun shade(color: Color, factor: Float): Color = Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = color.alpha
    )

    fun drawVehicleSideProfile(
        scope: DrawScope,
        vehicleId: VehicleId,
        mods: VehicleModConfig,
        centerX: Float,
        groundY: Float,
        scale: Float,
        bobOffsetY: Float = 0f,
        wheelSpinDeg: Float = 0f,
        lightsOn: Boolean = true
    ) = with(scope) {
        val bodyColor = mods.paint.color
        val bodyDark = shade(bodyColor, 0.72f)
        val bodyLight = shade(bodyColor, 1.16f)
        val liftPx = mods.liftKit.extraHeightM * 78f * scale
        val tireRadius = (23f * mods.tireType.visualThickness.coerceAtMost(1.18f)) * scale
        val wheelY = groundY - tireRadius
        val chassisLiftY = wheelY - liftPx * 0.75f - 8f * scale + bobOffsetY

        // Ambient contact shadow on studio floor
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent),
                center = Offset(centerX, groundY + 4f * scale),
                radius = 165f * scale
            ),
            topLeft = Offset(centerX - 155f * scale, groundY - 12f * scale),
            size = Size(310f * scale, 28f * scale)
        )

        val frontWheelX: Float
        val rearWheelX: Float
        val bodyLen: Float
        when (vehicleId) {
            VehicleId.BOLERO_CAMPER -> {
                bodyLen = 290f * scale
                frontWheelX = centerX + 90f * scale
                rearWheelX = centerX - 88f * scale
            }
            VehicleId.SCORPIO_S11 -> {
                bodyLen = 264f * scale
                frontWheelX = centerX + 82f * scale
                rearWheelX = centerX - 80f * scale
            }
            VehicleId.OMNI_VAN -> {
                bodyLen = 212f * scale
                frontWheelX = centerX + 64f * scale
                rearWheelX = centerX - 66f * scale
            }
            VehicleId.SUMO_GOLD -> {
                bodyLen = 258f * scale
                frontWheelX = centerX + 78f * scale
                rearWheelX = centerX - 80f * scale
            }
        }
        val leftX = centerX - bodyLen * 0.5f
        val rightX = centerX + bodyLen * 0.5f

        // Suspension struts / frame rails visible when lifted
        drawLine(
            color = Color(0xFF2B313A),
            start = Offset(rearWheelX, wheelY),
            end = Offset(frontWheelX, wheelY),
            strokeWidth = 7f * scale,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF475569),
            start = Offset(rearWheelX, wheelY),
            end = Offset(rearWheelX, chassisLiftY - 8f * scale),
            strokeWidth = 6f * scale
        )
        drawLine(
            color = Color(0xFF475569),
            start = Offset(frontWheelX, wheelY),
            end = Offset(frontWheelX, chassisLiftY - 8f * scale),
            strokeWidth = 6f * scale
        )

        // Exhaust pipe tail
        if (mods.exhaustStage != ExhaustStage.STOCK) {
            val pipeColor = if (mods.exhaustStage == ExhaustStage.STAGE_2_TURBO) Color(0xFFCBD5E1) else Color(0xFF94A3B8)
            drawRoundRect(
                color = pipeColor,
                topLeft = Offset(leftX - 10f * scale, chassisLiftY + 2f * scale),
                size = Size(20f * scale, 7f * scale),
                cornerRadius = CornerRadius(3f * scale)
            )
        }

        // Headlight glow beam
        if (lightsOn) {
            val beam = Path().apply {
                moveTo(rightX - 4f * scale, chassisLiftY - 28f * scale)
                lineTo(rightX + 95f * scale, chassisLiftY - 58f * scale)
                lineTo(rightX + 95f * scale, groundY - 4f * scale)
                lineTo(rightX - 4f * scale, chassisLiftY - 12f * scale)
                close()
            }
            drawPath(
                path = beam,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.36f), Color.Transparent),
                    startX = rightX,
                    endX = rightX + 95f * scale
                )
            )
        }

        // Main silhouette body + cabin per model
        val bodyBrush = Brush.verticalGradient(
            colors = listOf(bodyLight, bodyColor, bodyDark),
            startY = chassisLiftY - 105f * scale,
            endY = chassisLiftY + 6f * scale
        )

        val roofTopY: Float
        val cabinFrontX: Float
        val cabinRearX: Float

        when (vehicleId) {
            VehicleId.BOLERO_CAMPER -> {
                roofTopY = chassisLiftY - 98f * scale
                cabinFrontX = rightX - 66f * scale
                cabinRearX = leftX + 86f * scale

                val lower = Path().apply {
                    moveTo(leftX, chassisLiftY - 46f * scale)
                    lineTo(rightX - 64f * scale, chassisLiftY - 46f * scale)
                    lineTo(rightX - 58f * scale, chassisLiftY - 48f * scale)
                    lineTo(rightX - 4f * scale, chassisLiftY - 42f * scale)
                    lineTo(rightX, chassisLiftY - 14f * scale)
                    lineTo(rightX - 4f * scale, chassisLiftY + 4f * scale)
                    lineTo(leftX + 4f * scale, chassisLiftY + 4f * scale)
                    lineTo(leftX, chassisLiftY - 8f * scale)
                    close()
                }
                drawPath(lower, brush = bodyBrush)

                // Double cab upper greenhouse
                val cab = Path().apply {
                    moveTo(cabinRearX, chassisLiftY - 45f * scale)
                    lineTo(cabinRearX + 2f * scale, roofTopY)
                    lineTo(cabinFrontX - 18f * scale, roofTopY)
                    lineTo(cabinFrontX + 8f * scale, chassisLiftY - 44f * scale)
                    close()
                }
                drawPath(cab, brush = bodyBrush)

                // Camper rear bed box divider
                drawLine(
                    color = bodyDark.copy(alpha = 0.8f),
                    start = Offset(cabinRearX - 4f * scale, chassisLiftY - 45f * scale),
                    end = Offset(cabinRearX - 4f * scale, chassisLiftY + 3f * scale),
                    strokeWidth = 2.5f * scale
                )
                // Tinted double-cab windows
                val winFront = Path().apply {
                    moveTo(cabinRearX + 54f * scale, chassisLiftY - 48f * scale)
                    lineTo(cabinRearX + 54f * scale, roofTopY + 8f * scale)
                    lineTo(cabinFrontX - 20f * scale, roofTopY + 8f * scale)
                    lineTo(cabinFrontX - 2f * scale, chassisLiftY - 48f * scale)
                    close()
                }
                val winRear = Path().apply {
                    moveTo(cabinRearX + 10f * scale, chassisLiftY - 48f * scale)
                    lineTo(cabinRearX + 10f * scale, roofTopY + 8f * scale)
                    lineTo(cabinRearX + 47f * scale, roofTopY + 8f * scale)
                    lineTo(cabinRearX + 47f * scale, chassisLiftY - 48f * scale)
                    close()
                }
                drawPath(winFront, Color(0xFF0F172A))
                drawPath(winRear, Color(0xFF0F172A))
                // Camper tarp option on bed
                if (mods.roofSetup == RoofSetup.CARGO_TARP) {
                    val tarp = Path().apply {
                        moveTo(leftX + 3f * scale, chassisLiftY - 46f * scale)
                        lineTo(leftX + 10f * scale, roofTopY + 2f * scale)
                        lineTo(cabinRearX - 2f * scale, roofTopY + 2f * scale)
                        lineTo(cabinRearX - 2f * scale, chassisLiftY - 46f * scale)
                        close()
                    }
                    drawPath(tarp, Color(0xFF3F4A3C))
                    drawLine(
                        color = Color(0xFF1F2937),
                        start = Offset(leftX + 36f * scale, roofTopY + 4f * scale),
                        end = Offset(leftX + 36f * scale, chassisLiftY - 46f * scale),
                        strokeWidth = 2f * scale
                    )
                    drawLine(
                        color = Color(0xFF1F2937),
                        start = Offset(leftX + 64f * scale, roofTopY + 4f * scale),
                        end = Offset(leftX + 64f * scale, chassisLiftY - 46f * scale),
                        strokeWidth = 2f * scale
                    )
                }
            }

            VehicleId.SCORPIO_S11 -> {
                roofTopY = chassisLiftY - 104f * scale
                cabinFrontX = rightX - 66f * scale
                cabinRearX = leftX + 8f * scale

                val lower = Path().apply {
                    moveTo(leftX, chassisLiftY - 44f * scale)
                    lineTo(leftX + 6f * scale, roofTopY)
                    lineTo(cabinFrontX - 18f * scale, roofTopY)
                    lineTo(cabinFrontX + 8f * scale, chassisLiftY - 48f * scale)
                    lineTo(rightX - 4f * scale, chassisLiftY - 42f * scale)
                    lineTo(rightX, chassisLiftY - 10f * scale)
                    lineTo(rightX - 4f * scale, chassisLiftY + 5f * scale)
                    lineTo(leftX + 4f * scale, chassisLiftY + 5f * scale)
                    close()
                }
                drawPath(lower, brush = bodyBrush)

                // Dark clad lower skirts
                drawRoundRect(
                    color = Color(0xFF1E242C),
                    topLeft = Offset(leftX + 2f * scale, chassisLiftY - 14f * scale),
                    size = Size(bodyLen - 6f * scale, 18f * scale),
                    cornerRadius = CornerRadius(4f * scale)
                )

                // Side windows
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(leftX + 18f * scale, roofTopY + 9f * scale),
                    size = Size(165f * scale, 39f * scale),
                    cornerRadius = CornerRadius(6f * scale)
                )
                // B & C pillars
                drawRect(bodyColor, Offset(leftX + 76f * scale, roofTopY + 8f * scale), Size(8f * scale, 41f * scale))
                drawRect(bodyColor, Offset(leftX + 130f * scale, roofTopY + 8f * scale), Size(8f * scale, 41f * scale))
            }

            VehicleId.OMNI_VAN -> {
                roofTopY = chassisLiftY - 96f * scale
                cabinFrontX = rightX - 12f * scale
                cabinRearX = leftX + 6f * scale

                val box = Path().apply {
                    moveTo(leftX + 2f * scale, chassisLiftY + 2f * scale)
                    lineTo(leftX, chassisLiftY - 44f * scale)
                    lineTo(leftX + 6f * scale, roofTopY)
                    lineTo(rightX - 24f * scale, roofTopY)
                    lineTo(rightX - 4f * scale, chassisLiftY - 44f * scale)
                    lineTo(rightX, chassisLiftY - 8f * scale)
                    lineTo(rightX - 4f * scale, chassisLiftY + 2f * scale)
                    close()
                }
                drawPath(box, brush = bodyBrush)

                // Iconic wrap windows
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(leftX + 14f * scale, roofTopY + 10f * scale),
                    size = Size(bodyLen - 42f * scale, 36f * scale),
                    cornerRadius = CornerRadius(5f * scale)
                )
                drawRect(bodyColor, Offset(leftX + 76f * scale, roofTopY + 9f * scale), Size(7f * scale, 38f * scale))
                drawRect(bodyColor, Offset(leftX + 130f * scale, roofTopY + 9f * scale), Size(7f * scale, 38f * scale))
            }

            VehicleId.SUMO_GOLD -> {
                roofTopY = chassisLiftY - 106f * scale
                cabinFrontX = rightX - 60f * scale
                cabinRearX = leftX + 6f * scale

                val box = Path().apply {
                    moveTo(leftX + 2f * scale, chassisLiftY + 4f * scale)
                    lineTo(leftX, roofTopY + 4f * scale)
                    lineTo(leftX + 8f * scale, roofTopY)
                    lineTo(cabinFrontX - 14f * scale, roofTopY)
                    lineTo(cabinFrontX + 8f * scale, chassisLiftY - 48f * scale)
                    lineTo(rightX - 4f * scale, chassisLiftY - 44f * scale)
                    lineTo(rightX, chassisLiftY - 10f * scale)
                    lineTo(rightX - 4f * scale, chassisLiftY + 4f * scale)
                    close()
                }
                drawPath(box, brush = bodyBrush)

                // Rear spare tire mounted on back door!
                drawRoundRect(
                    color = Color(0xFF171A1F),
                    topLeft = Offset(leftX - 12f * scale, chassisLiftY - 58f * scale),
                    size = Size(13f * scale, 40f * scale),
                    cornerRadius = CornerRadius(4f * scale)
                )
                // Large panoramic mountain jeep windows
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(leftX + 14f * scale, roofTopY + 10f * scale),
                    size = Size(172f * scale, 40f * scale),
                    cornerRadius = CornerRadius(4f * scale)
                )
                drawRect(bodyColor, Offset(leftX + 74f * scale, roofTopY + 9f * scale), Size(7f * scale, 42f * scale))
                drawRect(bodyColor, Offset(leftX + 132f * scale, roofTopY + 9f * scale), Size(7f * scale, 42f * scale))
            }
        }

        // Livery graphics
        when (mods.livery) {
            LiveryStyle.TAXI_STRIPE -> {
                drawRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(leftX + 2f * scale, chassisLiftY - 30f * scale),
                    size = Size(bodyLen - 6f * scale, 7f * scale)
                )
                drawRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(leftX + 2f * scale, chassisLiftY - 23f * scale),
                    size = Size(bodyLen - 6f * scale, 3f * scale)
                )
            }
            LiveryStyle.OVERLAND -> {
                drawRect(
                    color = Color(0xFFF59E0B).copy(alpha = 0.9f),
                    topLeft = Offset(leftX + 14f * scale, chassisLiftY - 32f * scale),
                    size = Size(bodyLen * 0.56f, 5f * scale)
                )
                drawRect(
                    color = Color(0xFF14B8A6).copy(alpha = 0.9f),
                    topLeft = Offset(leftX + 26f * scale, chassisLiftY - 25f * scale),
                    size = Size(bodyLen * 0.42f, 4f * scale)
                )
            }
            LiveryStyle.RALLY -> {
                drawPath(
                    path = Path().apply {
                        moveTo(leftX + 20f * scale, chassisLiftY - 4f * scale)
                        lineTo(leftX + 60f * scale, chassisLiftY - 42f * scale)
                        lineTo(leftX + 86f * scale, chassisLiftY - 42f * scale)
                        lineTo(leftX + 46f * scale, chassisLiftY - 4f * scale)
                        close()
                    },
                    color = Color(0xFFF59E0B)
                )
                drawPath(
                    path = Path().apply {
                        moveTo(leftX + 54f * scale, chassisLiftY - 4f * scale)
                        lineTo(leftX + 94f * scale, chassisLiftY - 42f * scale)
                        lineTo(leftX + 108f * scale, chassisLiftY - 42f * scale)
                        lineTo(leftX + 68f * scale, chassisLiftY - 4f * scale)
                        close()
                    },
                    color = Color(0xFFE11D48)
                )
            }
            LiveryStyle.CLEAN -> Unit
        }

        // Snorkel intake on A-pillar
        if (mods.snorkel) {
            val sx = cabinFrontX + 4f * scale
            drawLine(
                color = Color(0xFF111827),
                start = Offset(sx + 8f * scale, chassisLiftY - 42f * scale),
                end = Offset(sx - 6f * scale, roofTopY - 8f * scale),
                strokeWidth = 6f * scale,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = Color(0xFF1F2937),
                topLeft = Offset(sx - 11f * scale, roofTopY - 14f * scale),
                size = Size(12f * scale, 8f * scale),
                cornerRadius = CornerRadius(2f * scale)
            )
        }

        // Roof Rack / Luggage Carrier
        when (mods.roofSetup) {
            RoofSetup.LUGGAGE_CARRIER, RoofSetup.OVERLAND_RACK -> {
                val rackL = cabinRearX + 8f * scale
                val rackR = cabinFrontX - 18f * scale
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(rackL, roofTopY - 6f * scale),
                    end = Offset(rackR, roofTopY - 6f * scale),
                    strokeWidth = 4f * scale
                )
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(rackL + 4f * scale, roofTopY),
                    end = Offset(rackL + 4f * scale, roofTopY - 6f * scale),
                    strokeWidth = 3f * scale
                )
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(rackR - 4f * scale, roofTopY),
                    end = Offset(rackR - 4f * scale, roofTopY - 6f * scale),
                    strokeWidth = 3f * scale
                )
                if (mods.roofSetup == RoofSetup.OVERLAND_RACK) {
                    // Jerry can & expedition box
                    drawRoundRect(
                        color = Color(0xFFDC2626),
                        topLeft = Offset(rackL + 8f * scale, roofTopY - 18f * scale),
                        size = Size(16f * scale, 12f * scale),
                        cornerRadius = CornerRadius(2f * scale)
                    )
                    drawRoundRect(
                        color = Color(0xFF334155),
                        topLeft = Offset(rackL + 30f * scale, roofTopY - 16f * scale),
                        size = Size(34f * scale, 10f * scale),
                        cornerRadius = CornerRadius(2f * scale)
                    )
                }
            }
            else -> Unit
        }

        // LED Roof Light Bar
        if (mods.ledLightBar) {
            val lx = cabinFrontX - 16f * scale
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(lx - 4f * scale, roofTopY - 9f * scale),
                size = Size(10f * scale, 7f * scale),
                cornerRadius = CornerRadius(2f * scale)
            )
            if (lightsOn) {
                drawCircle(
                    color = Color(0xFFFEF08A),
                    radius = 4.5f * scale,
                    center = Offset(lx + 6f * scale, roofTopY - 5.5f * scale)
                )
            }
        }

        // Front Bumper / Bullbar
        when (mods.bumperType) {
            BumperType.STOCK -> Unit
            BumperType.CHROME_BULLBAR -> {
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(rightX + 2f * scale, chassisLiftY + 2f * scale),
                    end = Offset(rightX + 10f * scale, chassisLiftY - 26f * scale),
                    strokeWidth = 4.5f * scale,
                    cap = StrokeCap.Round
                )
            }
            BumperType.WINCH_HEAVY -> {
                drawRoundRect(
                    color = Color(0xFF1F2937),
                    topLeft = Offset(rightX - 4f * scale, chassisLiftY - 14f * scale),
                    size = Size(15f * scale, 18f * scale),
                    cornerRadius = CornerRadius(3f * scale)
                )
                drawLine(
                    color = Color(0xFFF59E0B),
                    start = Offset(rightX + 2f * scale, chassisLiftY - 14f * scale),
                    end = Offset(rightX + 12f * scale, chassisLiftY - 30f * scale),
                    strokeWidth = 4.5f * scale,
                    cap = StrokeCap.Round
                )
            }
        }

        // Headlight & taillight lenses
        drawRoundRect(
            color = if (lightsOn) Color(0xFFFEF3C7) else Color(0xFFCBD5E1),
            topLeft = Offset(rightX - 7f * scale, chassisLiftY - 32f * scale),
            size = Size(7f * scale, 12f * scale),
            cornerRadius = CornerRadius(2f * scale)
        )
        drawRoundRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(leftX, chassisLiftY - 30f * scale),
            size = Size(5f * scale, 14f * scale),
            cornerRadius = CornerRadius(2f * scale)
        )

        // Wheel arches cutout shadow
        drawCircle(Color(0xFF0A0D12), radius = tireRadius + 5f * scale, center = Offset(rearWheelX, wheelY - 2f * scale))
        drawCircle(Color(0xFF0A0D12), radius = tireRadius + 5f * scale, center = Offset(frontWheelX, wheelY - 2f * scale))

        // Wheels & Alloy Rims
        drawSideWheel(rearWheelX, wheelY, tireRadius, mods.tireType.visualThickness, wheelSpinDeg)
        drawSideWheel(frontWheelX, wheelY, tireRadius, mods.tireType.visualThickness, wheelSpinDeg)
    }

    private fun DrawScope.drawSideWheel(cx: Float, cy: Float, r: Float, treadThick: Float, spinDeg: Float) {
        drawCircle(color = Color(0xFF171A1F), radius = r, center = Offset(cx, cy))
        drawCircle(
            color = Color(0xFF2B313B),
            radius = r * 0.96f,
            center = Offset(cx, cy),
            style = Stroke(width = r * 0.14f * treadThick)
        )
        // Alloy hub
        drawCircle(color = Color(0xFFCBD5E1), radius = r * 0.56f, center = Offset(cx, cy))
        drawCircle(color = Color(0xFF334155), radius = r * 0.44f, center = Offset(cx, cy))
        rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
            for (i in 0 until 5) {
                rotate(degrees = i * 72f, pivot = Offset(cx, cy)) {
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = Offset(cx, cy),
                        end = Offset(cx, cy - r * 0.52f),
                        strokeWidth = r * 0.14f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        drawCircle(color = Color(0xFF94A3B8), radius = r * 0.14f, center = Offset(cx, cy))
    }

    /**
     * Detailed shaded Rear 3/4 view for the immersive Chase 3D camera.
     */
    fun drawVehicle3DRear(
        scope: DrawScope,
        vehicleId: VehicleId,
        mods: VehicleModConfig,
        cx: Float,
        groundY: Float,
        scale: Float,
        bodyRollRad: Float = 0f,
        bodyPitchRad: Float = 0f,
        bouncePx: Float = 0f,
        brakeOn: Boolean = false,
        reverseOn: Boolean = false,
        lightsOn: Boolean = true,
        hazardOn: Boolean = false,
        blinkOn: Boolean = false
    ) = with(scope) {
        val bodyColor = mods.paint.color
        val bodyDark = shade(bodyColor, 0.72f)
        val bodyLight = shade(bodyColor, 1.15f)
        val w = when (vehicleId) {
            VehicleId.OMNI_VAN -> 118f * scale
            VehicleId.BOLERO_CAMPER -> 142f * scale
            VehicleId.SCORPIO_S11 -> 150f * scale
            VehicleId.SUMO_GOLD -> 138f * scale
        }
        val h = when (vehicleId) {
            VehicleId.OMNI_VAN -> 116f * scale
            VehicleId.BOLERO_CAMPER -> 118f * scale
            VehicleId.SCORPIO_S11 -> 124f * scale
            VehicleId.SUMO_GOLD -> 128f * scale
        }
        val liftPx = mods.liftKit.extraHeightM * 70f * scale
        val tireW = (24f * mods.tireType.visualThickness) * scale
        val tireH = 38f * scale
        val baseY = groundY - 22f * scale - liftPx + bouncePx + bodyPitchRad * 24f * scale

        // Ground shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
                center = Offset(cx, groundY - 4f * scale),
                radius = w * 0.68f
            ),
            topLeft = Offset(cx - w * 0.64f, groundY - 18f * scale),
            size = Size(w * 1.28f, 28f * scale)
        )

        // Rear tires planted on ground
        drawRoundRect(
            color = Color(0xFF14181F),
            topLeft = Offset(cx - w * 0.49f - tireW * 0.1f, groundY - tireH),
            size = Size(tireW, tireH),
            cornerRadius = CornerRadius(6f * scale)
        )
        drawRoundRect(
            color = Color(0xFF14181F),
            topLeft = Offset(cx + w * 0.49f - tireW * 0.9f, groundY - tireH),
            size = Size(tireW, tireH),
            cornerRadius = CornerRadius(6f * scale)
        )
        // Rear axle differential pumpkin (authentic 4x4 detail!)
        if (vehicleId.supportsFourWd) {
            drawLine(
                color = Color(0xFF28303B),
                start = Offset(cx - w * 0.40f, groundY - tireH * 0.52f),
                end = Offset(cx + w * 0.40f, groundY - tireH * 0.52f),
                strokeWidth = 7f * scale
            )
            drawCircle(
                color = Color(0xFF1F2730),
                radius = 10f * scale,
                center = Offset(cx, groundY - tireH * 0.52f)
            )
        }

        // Body group rolls smoothly with cornering load!
        withTransform({
            rotate(degrees = bodyRollRad * 46f, pivot = Offset(cx, baseY - h * 0.25f))
        }) {
            val topY = baseY - h
            val bodyGrad = Brush.verticalGradient(
                colors = listOf(bodyLight, bodyColor, bodyDark),
                startY = topY,
                endY = baseY
            )

            // Lower body / fenders
            drawRoundRect(
                brush = bodyGrad,
                topLeft = Offset(cx - w * 0.5f, baseY - h * 0.56f),
                size = Size(w, h * 0.56f),
                cornerRadius = CornerRadius(10f * scale)
            )

            // Upper greenhouse
            val cabinW = when (vehicleId) {
                VehicleId.OMNI_VAN -> w * 0.92f
                VehicleId.BOLERO_CAMPER -> w * 0.88f
                else -> w * 0.88f
            }
            drawRoundRect(
                brush = bodyGrad,
                topLeft = Offset(cx - cabinW * 0.5f, topY),
                size = Size(cabinW, h * 0.52f),
                cornerRadius = CornerRadius(12f * scale)
            )

            // Camper tarp cover if selected on Bolero Camper
            if (vehicleId == VehicleId.BOLERO_CAMPER && mods.roofSetup == RoofSetup.CARGO_TARP) {
                drawRoundRect(
                    color = Color(0xFF3E4C3B),
                    topLeft = Offset(cx - cabinW * 0.48f, topY + 2f * scale),
                    size = Size(cabinW * 0.96f, h * 0.46f),
                    cornerRadius = CornerRadius(8f * scale)
                )
            } else {
                // Rear window glass
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF1E293B), Color(0xFF090D14))
                    ),
                    topLeft = Offset(cx - cabinW * 0.41f, topY + 10f * scale),
                    size = Size(cabinW * 0.82f, h * 0.32f),
                    cornerRadius = CornerRadius(6f * scale)
                )
                // Glass reflection sheen
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(cx - cabinW * 0.30f, topY + 14f * scale),
                    end = Offset(cx - cabinW * 0.08f, topY + 34f * scale),
                    strokeWidth = 3.5f * scale,
                    cap = StrokeCap.Round
                )
            }

            // Roof Rack / LED Bar silhouette
            if (mods.roofSetup == RoofSetup.LUGGAGE_CARRIER || mods.roofSetup == RoofSetup.OVERLAND_RACK) {
                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(cx - cabinW * 0.42f, topY - 10f * scale),
                    size = Size(cabinW * 0.84f, 9f * scale),
                    cornerRadius = CornerRadius(3f * scale)
                )
                if (mods.roofSetup == RoofSetup.OVERLAND_RACK) {
                    drawRect(Color(0xFFDC2626), Offset(cx - cabinW * 0.36f, topY - 18f * scale), Size(18f * scale, 10f * scale))
                    drawRect(Color(0xFF475569), Offset(cx - cabinW * 0.05f, topY - 17f * scale), Size(38f * scale, 9f * scale))
                }
            }
            if (mods.snorkel) {
                drawRoundRect(
                    color = Color(0xFF111827),
                    topLeft = Offset(cx + cabinW * 0.46f, topY - 6f * scale),
                    size = Size(8f * scale, h * 0.46f),
                    cornerRadius = CornerRadius(3f * scale)
                )
            }

            // Livery stripe across tailgate
            if (mods.livery == LiveryStyle.TAXI_STRIPE) {
                drawRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(cx - w * 0.49f, baseY - h * 0.34f),
                    size = Size(w * 0.98f, 8f * scale)
                )
            } else if (mods.livery == LiveryStyle.RALLY) {
                drawRect(Color(0xFFF59E0B), Offset(cx - w * 0.14f, baseY - h * 0.54f), Size(w * 0.10f, h * 0.46f))
                drawRect(Color(0xFFE11D48), Offset(cx + w * 0.04f, baseY - h * 0.54f), Size(w * 0.10f, h * 0.46f))
            }

            // Rear-mounted spare tire on Sumo Gold
            if (vehicleId == VehicleId.SUMO_GOLD) {
                drawCircle(Color(0xFF111827), radius = 24f * scale, center = Offset(cx, baseY - h * 0.32f))
                drawCircle(Color(0xFF475569), radius = 14f * scale, center = Offset(cx, baseY - h * 0.32f))
                drawCircle(Color(0xFFCBD5E1), radius = 7f * scale, center = Offset(cx, baseY - h * 0.32f))
            }

            // Nepali Embossed License Plate (White/Red tint)
            drawRoundRect(
                color = if (mods.livery == LiveryStyle.TAXI_STRIPE) Color(0xFF111827) else Color(0xFFDC2626),
                topLeft = Offset(cx - 26f * scale, baseY - h * 0.24f),
                size = Size(52f * scale, 14f * scale),
                cornerRadius = CornerRadius(2.5f * scale)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(cx - 20f * scale, baseY - h * 0.20f),
                size = Size(40f * scale, 4f * scale),
                cornerRadius = CornerRadius(1f * scale)
            )

            // Tail lamps & brake glow
            val tailColor = if (brakeOn) Color(0xFFFF1F4B) else if (lightsOn) Color(0xFFB91C1C) else Color(0xFF7F1D1D)
            val tailGlow = if (brakeOn) 0.55f else if (lightsOn) 0.22f else 0f
            val lampW = 18f * scale
            val lampH = 26f * scale
            val lampY = baseY - h * 0.46f

            if (tailGlow > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFF2D55).copy(alpha = tailGlow), Color.Transparent)
                    ),
                    radius = 28f * scale,
                    center = Offset(cx - w * 0.40f, lampY + lampH * 0.5f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFF2D55).copy(alpha = tailGlow), Color.Transparent)
                    ),
                    radius = 28f * scale,
                    center = Offset(cx + w * 0.40f, lampY + lampH * 0.5f)
                )
            }
            drawRoundRect(tailColor, Offset(cx - w * 0.46f, lampY), Size(lampW, lampH), CornerRadius(3f * scale))
            drawRoundRect(tailColor, Offset(cx + w * 0.46f - lampW, lampY), Size(lampW, lampH), CornerRadius(3f * scale))

            // Reverse lights
            if (reverseOn) {
                drawRect(Color.White, Offset(cx - w * 0.44f, lampY + lampH * 0.6f), Size(lampW * 0.7f, 6f * scale))
                drawRect(Color.White, Offset(cx + w * 0.44f - lampW * 0.7f, lampY + lampH * 0.6f), Size(lampW * 0.7f, 6f * scale))
            }

            // Hazard blinkers
            if (hazardOn && blinkOn) {
                drawCircle(Color(0xFFFBBF24), radius = 8f * scale, center = Offset(cx - w * 0.42f, lampY + 5f * scale))
                drawCircle(Color(0xFFFBBF24), radius = 8f * scale, center = Offset(cx + w * 0.42f, lampY + 5f * scale))
            }

            // Rear heavy bumper
            val bumperColor = if (mods.bumperType == BumperType.CHROME_BULLBAR) Color(0xFFCBD5E1) else Color(0xFF1F2730)
            drawRoundRect(
                color = bumperColor,
                topLeft = Offset(cx - w * 0.52f, baseY - 11f * scale),
                size = Size(w * 1.04f, 13f * scale),
                cornerRadius = CornerRadius(4f * scale)
            )
            // Exhaust tip
            val pipeX = cx + w * 0.30f
            drawCircle(Color(0xFF0F172A), radius = (if (mods.exhaustStage == ExhaustStage.STOCK) 5f else 7.5f) * scale, center = Offset(pipeX, baseY + 4f * scale))
        }
    }

    /**
     * Crisp top-down vector vehicle for Open World 2D mode & mini-map / peers.
     */
    fun drawVehicleTopDown(
        scope: DrawScope,
        vehicleId: VehicleId,
        mods: VehicleModConfig,
        cx: Float,
        cy: Float,
        headingRad: Float,
        steerRad: Float,
        pxPerMeter: Float,
        brakeOn: Boolean = false,
        lightsOn: Boolean = false
    ) = with(scope) {
        val len = vehicleId.lengthM * pxPerMeter
        val wid = vehicleId.widthM * pxPerMeter
        val bodyColor = mods.paint.color
        val bodyDark = shade(bodyColor, 0.70f)

        rotate(degrees = headingRad * (180f / Math.PI.toFloat()), pivot = Offset(cx, cy)) {
            // Headlight beam cones
            if (lightsOn) {
                val beam = Path().apply {
                    moveTo(cx + len * 0.46f, cy - wid * 0.32f)
                    lineTo(cx + len * 2.2f, cy - wid * 1.1f)
                    lineTo(cx + len * 2.2f, cy + wid * 1.1f)
                    lineTo(cx + len * 0.46f, cy + wid * 0.32f)
                    close()
                }
                drawPath(
                    path = beam,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFFEF08A).copy(alpha = 0.28f), Color.Transparent),
                        startX = cx + len * 0.4f,
                        endX = cx + len * 2.2f
                    )
                )
            }

            // Ground shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.42f),
                topLeft = Offset(cx - len * 0.5f + 2f, cy - wid * 0.5f + 3f),
                size = Size(len, wid),
                cornerRadius = CornerRadius(wid * 0.2f)
            )

            // 4 wheels (front two rotate with steerAngle!)
            val wheelL = len * 0.20f
            val wheelW = wid * 0.16f * mods.tireType.visualThickness
            val frontX = cx + len * 0.30f
            val rearX = cx - len * 0.30f
            for (sy in listOf(-1f, 1f)) {
                val wy = cy + sy * wid * 0.48f
                // Rear wheel
                drawRoundRect(Color(0xFF111827), Offset(rearX - wheelL * 0.5f, wy - wheelW * 0.5f), Size(wheelL, wheelW), CornerRadius(2f))
                // Front steering wheel
                rotate(degrees = steerRad * (180f / Math.PI.toFloat()), pivot = Offset(frontX, wy)) {
                    drawRoundRect(Color(0xFF111827), Offset(frontX - wheelL * 0.5f, wy - wheelW * 0.5f), Size(wheelL, wheelW), CornerRadius(2f))
                }
            }

            // Body shell
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(cx - len * 0.5f, cy - wid * 0.5f),
                size = Size(len, wid),
                cornerRadius = CornerRadius(wid * 0.18f)
            )
            // Subtle trim outline
            drawRoundRect(
                color = bodyDark,
                topLeft = Offset(cx - len * 0.5f, cy - wid * 0.5f),
                size = Size(len, wid),
                cornerRadius = CornerRadius(wid * 0.18f),
                style = Stroke(width = 1.6f)
            )

            // Bullbar front extension
            if (mods.bumperType != BumperType.STOCK) {
                drawLine(
                    color = if (mods.bumperType == BumperType.CHROME_BULLBAR) Color(0xFFE2E8F0) else Color(0xFFF59E0B),
                    start = Offset(cx + len * 0.52f, cy - wid * 0.38f),
                    end = Offset(cx + len * 0.52f, cy + wid * 0.38f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            // Windshield & Rear Glass / Pickup Bed
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(cx + len * 0.08f, cy - wid * 0.40f),
                size = Size(len * 0.18f, wid * 0.80f),
                cornerRadius = CornerRadius(3f)
            )
            if (vehicleId == VehicleId.BOLERO_CAMPER) {
                val bedColor = if (mods.roofSetup == RoofSetup.CARGO_TARP) Color(0xFF3F4A3C) else shade(bodyColor, 0.55f)
                drawRoundRect(
                    color = bedColor,
                    topLeft = Offset(cx - len * 0.46f, cy - wid * 0.42f),
                    size = Size(len * 0.36f, wid * 0.84f),
                    cornerRadius = CornerRadius(3f)
                )
            } else {
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(cx - len * 0.42f, cy - wid * 0.38f),
                    size = Size(len * 0.12f, wid * 0.76f),
                    cornerRadius = CornerRadius(2f)
                )
            }

            // Roof rack detail
            if (mods.roofSetup == RoofSetup.LUGGAGE_CARRIER || mods.roofSetup == RoofSetup.OVERLAND_RACK) {
                drawRoundRect(
                    color = Color(0xFF1F2937),
                    topLeft = Offset(cx - len * 0.16f, cy - wid * 0.34f),
                    size = Size(len * 0.24f, wid * 0.68f),
                    cornerRadius = CornerRadius(2f),
                    style = Stroke(width = 2f)
                )
            }

            // Taxi stripe
            if (mods.livery == LiveryStyle.TAXI_STRIPE) {
                drawRect(Color(0xFFF59E0B), Offset(cx - len * 0.46f, cy - wid * 0.06f), Size(len * 0.92f, wid * 0.12f))
            }

            // Brake light glow
            if (brakeOn || abs(steerRad) > 99f) {
                drawCircle(Color(0xFFFF1F4B), radius = wid * 0.16f, center = Offset(cx - len * 0.50f, cy - wid * 0.30f))
                drawCircle(Color(0xFFFF1F4B), radius = wid * 0.16f, center = Offset(cx - len * 0.50f, cy + wid * 0.30f))
            }
        }
    }
}
