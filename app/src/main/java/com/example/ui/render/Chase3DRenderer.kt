package com.example.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.MapId
import com.example.data.SurfaceType
import com.example.data.TimeOfDay
import com.example.engine.ParticleKind
import com.example.engine.PhysicsEngine
import com.example.engine.RemoteVehicleState
import com.example.engine.WorldMapBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pseudo-3D horizon perspective driving renderer featuring:
 * - Snow-capped Annapurna/Machhapuchhre Himalayan mountain parallax
 * - Dynamic Golden Hour / Daylight / Twilight Kathmandu atmospheres
 * - Spline-accurate curved/hilled roads with asphalt lane stripes, gravel, mud ruts, bridge planks & streams
 * - Nepali prayer-flag arches, stone houses, pagoda silhouettes, streetlamps & pine/rhododendron trees
 * - Projected AI & remote cross-platform multiplayer vehicles with brake lights
 * - Full Chase 3D rear car OR Hood Cockpit perspective
 */
object Chase3DRenderer {

    private data class SkyPalette(
        val skyTop: Color,
        val skyMid: Color,
        val skyHorizon: Color,
        val sunColor: Color,
        val peakShadow: Color,
        val peakSnow: Color,
        val ridgeFar: Color,
        val ridgeNear: Color,
        val mist: Color,
        val terrainDark: Color,
        val terrainLight: Color
    )

    private fun palette(timeOfDay: TimeOfDay, mapId: MapId): SkyPalette = when (timeOfDay) {
        TimeOfDay.GOLDEN_HOUR -> SkyPalette(
            skyTop = Color(0xFF1D3557),
            skyMid = Color(0xFF7B4B6A),
            skyHorizon = Color(0xFFF59E42),
            sunColor = Color(0xFFFFE599),
            peakShadow = Color(0xFF3E4563),
            peakSnow = Color(0xFFFFDFC4),
            ridgeFar = Color(0xFF2F3E4E),
            ridgeNear = Color(0xFF23382F),
            mist = Color(0xFFF4B678).copy(alpha = 0.25f),
            terrainDark = if (mapId == MapId.CITY_ROADS) Color(0xFF2B313B) else Color(0xFF2B4326),
            terrainLight = if (mapId == MapId.CITY_ROADS) Color(0xFF343B46) else Color(0xFF37542F)
        )
        TimeOfDay.DAYLIGHT -> SkyPalette(
            skyTop = Color(0xFF1E5799),
            skyMid = Color(0xFF5FA8D3),
            skyHorizon = Color(0xFFD6EAF8),
            sunColor = Color(0xFFFFF7CC),
            peakShadow = Color(0xFF5C728A),
            peakSnow = Color(0xFFF8FAFC),
            ridgeFar = Color(0xFF476A6F),
            ridgeNear = Color(0xFF2E5939),
            mist = Color(0xFFE0F2FE).copy(alpha = 0.30f),
            terrainDark = if (mapId == MapId.CITY_ROADS) Color(0xFF363D47) else Color(0xFF2E5C2A),
            terrainLight = if (mapId == MapId.CITY_ROADS) Color(0xFF414954) else Color(0xFF3B6E34)
        )
        TimeOfDay.TWILIGHT_NIGHT -> SkyPalette(
            skyTop = Color(0xFF090D16),
            skyMid = Color(0xFF141E30),
            skyHorizon = Color(0xFF354259),
            sunColor = Color(0xFFFBD38D),
            peakShadow = Color(0xFF172030),
            peakSnow = Color(0xFF94A3B8),
            ridgeFar = Color(0xFF141B26),
            ridgeNear = Color(0xFF0F171A),
            mist = Color(0xFF1E293B).copy(alpha = 0.42f),
            terrainDark = if (mapId == MapId.CITY_ROADS) Color(0xFF161B22) else Color(0xFF112018),
            terrainLight = if (mapId == MapId.CITY_ROADS) Color(0xFF1E242D) else Color(0xFF172B1F)
        )
    }

    fun render(
        scope: DrawScope,
        engine: PhysicsEngine,
        remotePeers: List<RemoteVehicleState>,
        timeOfDay: TimeOfDay,
        hoodMode: Boolean,
        animTimeSec: Float
    ) = with(scope) {
        val w = size.width
        val h = size.height
        val state = engine.state
        val map = engine.map
        val pal = palette(timeOfDay, map.mapId)

        // Subtle camera shake on bumps / impacts
        val shakeMag = (state.impactShake * 10f + if (state.speedKmh > 35f) state.surface.bumpiness * 3.5f else 0f)
        val shakeX = sin(animTimeSec * 43f) * shakeMag
        val shakeY = cos(animTimeSec * 37f) * shakeMag * 0.7f
        val horizonY = (h * (if (hoodMode) 0.45f else 0.41f)) + shakeY - state.bodyPitchRad * 42f

        // 1. Sky Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(pal.skyTop, pal.skyMid, pal.skyHorizon),
                startY = 0f,
                endY = horizonY + 12f
            ),
            size = Size(w, horizonY + 16f)
        )

        // Sun / Moon glow
        val sunOffset = ((state.heading / (2f * PI.toFloat())) * w * 1.1f)
        val sunX = ((w * 0.68f - sunOffset) % (w * 1.4f) + w * 1.4f) % (w * 1.4f) - w * 0.2f
        val sunY = horizonY * (if (timeOfDay == TimeOfDay.DAYLIGHT) 0.36f else 0.64f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.sunColor, pal.sunColor.copy(alpha = 0.25f), Color.Transparent),
                center = Offset(sunX, sunY),
                radius = w * 0.22f
            ),
            radius = w * 0.22f,
            center = Offset(sunX, sunY)
        )
        drawCircle(pal.sunColor, radius = w * 0.045f, center = Offset(sunX, sunY))

        // Twinkling stars in Twilight
        if (timeOfDay == TimeOfDay.TWILIGHT_NIGHT) {
            for (i in 0 until 26) {
                val sx = ((i * 197.3f - sunOffset * 0.3f) % w + w) % w
                val sy = (i * 53.7f) % (horizonY * 0.68f)
                val alpha = 0.35f + 0.4f * sin(animTimeSec * 2f + i)
                drawCircle(Color.White.copy(alpha = alpha), radius = if (i % 4 == 0) 2.2f else 1.3f, center = Offset(sx, sy))
            }
        }

        // 2. Parallax Snow-Capped Himalayan Peaks (Annapurna & Machhapuchhre Fishtail)
        val parallaxFar = state.heading * (w * 0.42f)
        drawMountainRange(
            w = w,
            baseY = horizonY + 8f,
            scrollPx = parallaxFar * 0.55f,
            heightScale = h * 0.20f,
            color = pal.peakShadow,
            snowColor = pal.peakSnow,
            frequency = 0.0055f,
            phase = 0.4f
        )

        // Valley mist band
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, pal.mist, Color.Transparent),
                startY = horizonY - 38f,
                endY = horizonY + 26f
            ),
            topLeft = Offset(0f, horizonY - 38f),
            size = Size(w, 64f)
        )

        // 3. Mid-ground green terraced Nepali ridges
        drawHillLayer(
            w = w,
            baseY = horizonY + 10f,
            scrollPx = parallaxFar * 0.9f,
            amp = h * 0.085f,
            color = pal.ridgeFar,
            phase = 1.2f
        )
        drawHillLayer(
            w = w,
            baseY = horizonY + 14f,
            scrollPx = parallaxFar * 1.35f,
            amp = h * 0.048f,
            color = pal.ridgeNear,
            phase = 2.7f
        )

        // Base ground fill below horizon
        drawRect(
            color = pal.terrainDark,
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY + 20f)
        )

        // 4. Pseudo-3D Projected Road Slices (back-to-front painter's algorithm)
        val roadPts = map.roadPoints
        val count = roadPts.size
        val baseIdx = state.roadSampleIndex
        val visibleSlices = 48
        val headingDiff = WorldMapBuilder.normalizeAngle(state.heading - roadPts[baseIdx].tangentAngle)
        val camLateralOffset = state.roadLateralOffset

        // Precompute projected slices
        val sliceX = FloatArray(visibleSlices + 1)
        val sliceY = FloatArray(visibleSlices + 1)
        val sliceHalfW = FloatArray(visibleSlices + 1)
        val sliceScale = FloatArray(visibleSlices + 1)

        var accumCurve = headingDiff * 2.2f
        var accumX = -camLateralOffset * 0.06f
        val drawDistFactor = h - horizonY

        for (i in 0..visibleSlices) {
            val idx = (baseIdx + i) % count
            val pt = roadPts[idx]
            val zRel = (i + 1).toFloat() / visibleSlices
            // Non-linear perspective depth
            val p = 1f / (1f + i * 0.165f)
            val screenY = horizonY + drawDistFactor * (p * 1.05f - 0.02f)
            val relElev = (pt.z - state.z) * p * 3.8f

            accumCurve += pt.curvature * 14.5f * (1f - zRel * 0.35f)
            accumX += accumCurve * 0.11f

            sliceScale[i] = p
            sliceX[i] = w * 0.5f + shakeX + (accumX - camLateralOffset * 0.085f) * w * p * 1.15f
            sliceY[i] = (screenY - relElev).coerceIn(horizonY - 40f, h + 120f)
            sliceHalfW[i] = (pt.width * 0.046f) * w * p * 1.38f
        }

        // Draw back-to-front road quads + props
        val allPeers = ArrayList<RemoteVehicleState>(engine.aiVehicles.size + remotePeers.size)
        allPeers.addAll(engine.aiVehicles)
        allPeers.addAll(remotePeers)

        for (i in visibleSlices - 1 downTo 0) {
            val idx = (baseIdx + i) % count
            val pt = roadPts[idx]
            val altBand = ((idx / 2) % 2 == 0)

            val x1 = sliceX[i]
            val y1 = sliceY[i]
            val hw1 = sliceHalfW[i]
            val x2 = sliceX[i + 1]
            val y2 = sliceY[i + 1]
            val hw2 = sliceHalfW[i + 1]
            val p = sliceScale[i]

            if (y1 <= y2) continue

            // Terrain stripes (alternating for strong speed sensation!)
            val terrColor = if (altBand) pal.terrainLight else pal.terrainDark
            drawRect(terrColor, Offset(0f, y2), Size(w, (y1 - y2) + 1.5f))

            // Road surface colors
            val (roadMain, shoulderColor) = when (pt.surface) {
                SurfaceType.ASPHALT -> {
                    val c = if (altBand) Color(0xFF2D333C) else Color(0xFF252A32)
                    val s = if (altBand) Color(0xFFCBD5E1) else Color(0xFFDC2626)
                    c to s
                }
                SurfaceType.GRAVEL -> {
                    val c = if (altBand) Color(0xFF8C735B) else Color(0xFF7D654E)
                    val s = if (altBand) Color(0xFF5D4D3B) else Color(0xFF4D3E2E)
                    c to s
                }
                SurfaceType.MUD -> {
                    val c = if (altBand) Color(0xFF5C4028) else Color(0xFF4D3520)
                    val s = Color(0xFF3E2B1A)
                    c to s
                }
                SurfaceType.BRIDGE_PLANKS -> {
                    val c = if (altBand) Color(0xFF6B4F35) else Color(0xFF59402B)
                    val s = Color(0xFFE5B567)
                    c to s
                }
                SurfaceType.WATER_SPLASH -> {
                    val c = if (altBand) Color(0xFF287294) else Color(0xFF1E5B7A)
                    val s = Color(0xFF67E8F9).copy(alpha = 0.6f)
                    c to s
                }
                SurfaceType.GRASS -> Color(0xFF3F6232) to Color(0xFF2D4A22)
            }

            // Shoulders / Curbs
            val curbW1 = hw1 * 1.12f
            val curbW2 = hw2 * 1.12f
            drawQuad(
                x2 - curbW2, y2,
                x2 + curbW2, y2,
                x1 + curbW1, y1,
                x1 - curbW1, y1,
                shoulderColor
            )
            // Main drivable road quad
            drawQuad(
                x2 - hw2, y2,
                x2 + hw2, y2,
                x1 + hw1, y1,
                x1 - hw1, y1,
                roadMain
            )

            // Center dashed line for City Asphalt roads
            if (pt.surface == SurfaceType.ASPHALT && altBand) {
                val cw1 = (hw1 * 0.03f).coerceAtLeast(1.2f)
                val cw2 = (hw2 * 0.03f).coerceAtLeast(1.0f)
                drawQuad(
                    x2 - cw2, y2,
                    x2 + cw2, y2,
                    x1 + cw1, y1,
                    x1 - cw1, y1,
                    Color(0xFFFDE68A).copy(alpha = 0.85f)
                )
            }

            // Zebra crosswalk strips
            if (pt.hasCrosswalk) {
                for (zIdx in -3..3) {
                    val frac = zIdx * 0.24f
                    val zw1 = hw1 * 0.08f
                    val zw2 = hw2 * 0.08f
                    drawQuad(
                        x2 + hw2 * frac - zw2, y2,
                        x2 + hw2 * frac + zw2, y2,
                        x1 + hw1 * frac + zw1, y1,
                        x1 + hw1 * frac - zw1, y1,
                        Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            // Mud ruts / wheel tracks texture
            if (pt.surface == SurfaceType.MUD || pt.surface == SurfaceType.GRAVEL) {
                val rutColor = if (pt.surface == SurfaceType.MUD) Color(0xFF3A2615) else Color(0xFF6B5642)
                for (side in listOf(-0.42f, 0.42f)) {
                    drawQuad(
                        x2 + hw2 * side - hw2 * 0.12f, y2,
                        x2 + hw2 * side + hw2 * 0.12f, y2,
                        x1 + hw1 * side + hw1 * 0.12f, y1,
                        x1 + hw1 * side - hw1 * 0.12f, y1,
                        rutColor.copy(alpha = 0.55f)
                    )
                }
            }

            // Bailey bridge guard railings
            if (pt.isBridge) {
                val railH = (26f * p).coerceAtLeast(4f)
                val railColor = Color(0xFFCBD5E1)
                drawLine(railColor, Offset(x1 - hw1, y1), Offset(x1 - hw1, y1 - railH), strokeWidth = (3f * p).coerceAtLeast(1f))
                drawLine(railColor, Offset(x1 + hw1, y1), Offset(x1 + hw1, y1 - railH), strokeWidth = (3f * p).coerceAtLeast(1f))
                drawLine(railColor, Offset(x1 - hw1, y1 - railH), Offset(x2 - hw2, y2 - railH * 0.85f), strokeWidth = (2.5f * p).coerceAtLeast(1f))
                drawLine(railColor, Offset(x1 + hw1, y1 - railH), Offset(x2 + hw2, y2 - railH * 0.85f), strokeWidth = (2.5f * p).coerceAtLeast(1f))
            }

            // Checkpoint gate neon arch
            val nextGate = map.checkpoints.getOrNull(state.nextCheckpointIdx)
            if (nextGate != null && hypot(pt.x - nextGate.x, pt.y - nextGate.y) < 10f) {
                val gateH = (90f * p).coerceAtLeast(14f)
                drawLine(Color(0xFFF59E0B), Offset(x1 - hw1, y1), Offset(x1 - hw1, y1 - gateH), strokeWidth = (6f * p).coerceAtLeast(2f))
                drawLine(Color(0xFFF59E0B), Offset(x1 + hw1, y1), Offset(x1 + hw1, y1 - gateH), strokeWidth = (6f * p).coerceAtLeast(2f))
                drawLine(Color(0xFF14B8A6), Offset(x1 - hw1, y1 - gateH), Offset(x1 + hw1, y1 - gateH), strokeWidth = (8f * p).coerceAtLeast(3f))
            }

            // Prayer-flag arches across Nepali village trails!
            if (pt.hasPrayerFlags && i in 2..36) {
                val archH = (86f * p).coerceAtLeast(12f)
                val flagColors = listOf(Color(0xFF2563EB), Color(0xFFF8FAFC), Color(0xFFDC2626), Color(0xFF16A34A), Color(0xFFFACC15))
                drawLine(Color(0xFF6B4F35), Offset(x1 - hw1 * 1.15f, y1), Offset(x1 - hw1 * 1.15f, y1 - archH), strokeWidth = (3f * p).coerceAtLeast(1f))
                drawLine(Color(0xFF6B4F35), Offset(x1 + hw1 * 1.15f, y1), Offset(x1 + hw1 * 1.15f, y1 - archH), strokeWidth = (3f * p).coerceAtLeast(1f))
                val segs = 10
                for (f in 0 until segs) {
                    val t = f.toFloat() / segs
                    val fx = (x1 - hw1 * 1.15f) + (hw1 * 2.3f) * t
                    val sag = sin(t * PI.toFloat()) * (16f * p)
                    val sway = sin(animTimeSec * 4.5f + f) * (2.5f * p)
                    drawRect(
                        color = flagColors[f % flagColors.size],
                        topLeft = Offset(fx, y1 - archH + sag + sway),
                        size = Size((hw1 * 0.19f).coerceAtLeast(2f), (12f * p).coerceAtLeast(2f))
                    )
                }
            }

            // Roadside props (houses, pagoda buildings, streetlamps, trees, boulders)
            if (i % 3 == 1 && i in 1..40) {
                for (side in listOf(-1f, 1f)) {
                    val propX = x1 + side * (hw1 * 1.38f + (i % 2) * hw1 * 0.25f)
                    if (pt.surface == SurfaceType.ASPHALT) {
                        if (i % 6 == 1) {
                            // Warm streetlamp
                            val lampH = 92f * p
                            drawLine(Color(0xFF475569), Offset(propX, y1), Offset(propX, y1 - lampH), strokeWidth = (3.5f * p).coerceAtLeast(1f))
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color(0xFFFDE68A).copy(alpha = 0.6f), Color.Transparent)),
                                radius = 24f * p,
                                center = Offset(propX, y1 - lampH)
                            )
                            drawCircle(Color(0xFFFEF08A), radius = (3.5f * p).coerceAtLeast(1.2f), center = Offset(propX, y1 - lampH))
                        } else {
                            // Kathmandu brick building
                            val bw = (78f * p).coerceAtLeast(8f)
                            val bh = (115f * p * (1f + (idx % 3) * 0.25f)).coerceAtLeast(14f)
                            val bx = if (side < 0) propX - bw - 14f * p else propX + 14f * p
                            drawRect(Color(0xFF5C3A31), Offset(bx, y1 - bh), Size(bw, bh))
                            drawRect(Color(0xFF3E2620), Offset(bx - 3f * p, y1 - bh - 6f * p), Size(bw + 6f * p, 9f * p))
                            // Warm lit windows
                            if (timeOfDay != TimeOfDay.DAYLIGHT) {
                                for (r in 0..2) {
                                    drawRect(
                                        Color(0xFFFBBF24).copy(alpha = 0.65f),
                                        Offset(bx + bw * 0.2f, y1 - bh * (0.28f + r * 0.26f)),
                                        Size(bw * 0.22f, bh * 0.12f)
                                    )
                                    drawRect(
                                        Color(0xFFFBBF24).copy(alpha = 0.65f),
                                        Offset(bx + bw * 0.58f, y1 - bh * (0.28f + r * 0.26f)),
                                        Size(bw * 0.22f, bh * 0.12f)
                                    )
                                }
                            }
                        }
                    } else {
                        // Nepali village pine/rhododendron or stone house
                        val seed = (idx + if (side > 0) 7 else 3) % 5
                        if (seed == 0 && i > 3) {
                            // Stone house with tin roof
                            val hw = (64f * p).coerceAtLeast(8f)
                            val hh = (44f * p).coerceAtLeast(6f)
                            val hx = if (side < 0) propX - hw - 10f * p else propX + 10f * p
                            drawRect(Color(0xFF8C7F70), Offset(hx, y1 - hh), Size(hw, hh))
                            val roof = Path().apply {
                                moveTo(hx - 6f * p, y1 - hh)
                                lineTo(hx + hw * 0.5f, y1 - hh - 22f * p)
                                lineTo(hx + hw + 6f * p, y1 - hh)
                                close()
                            }
                            drawPath(roof, Color(0xFF9A3412))
                        } else if (seed == 2) {
                            // Rhododendron tree (red blooms!)
                            val tr = (28f * p).coerceAtLeast(4f)
                            drawLine(Color(0xFF4A3728), Offset(propX, y1), Offset(propX, y1 - tr * 1.4f), strokeWidth = (5f * p).coerceAtLeast(1.5f))
                            drawCircle(Color(0xFF1F4F2B), tr, Offset(propX, y1 - tr * 1.6f))
                            drawCircle(Color(0xFFE11D48), tr * 0.3f, Offset(propX - tr * 0.3f, y1 - tr * 1.8f))
                            drawCircle(Color(0xFFE11D48), tr * 0.25f, Offset(propX + tr * 0.35f, y1 - tr * 1.4f))
                        } else {
                            // Himalayan pine tree
                            val th = (84f * p).coerceAtLeast(10f)
                            val tw = (34f * p).coerceAtLeast(5f)
                            drawLine(Color(0xFF3E2C1E), Offset(propX, y1), Offset(propX, y1 - th * 0.3f), strokeWidth = (5f * p).coerceAtLeast(1.5f))
                            val pine = Path().apply {
                                moveTo(propX, y1 - th)
                                lineTo(propX - tw, y1 - th * 0.2f)
                                lineTo(propX + tw, y1 - th * 0.2f)
                                close()
                            }
                            drawPath(pine, Color(0xFF1B4332))
                        }
                    }
                }
            }

            // Draw any AI / Remote Multiplayer vehicle sitting near this road slice
            for (peer in allPeers) {
                val distToSlice = hypot(peer.x - pt.x, peer.y - pt.y)
                if (distToSlice < 9.5f) {
                    val rightX = -sin(pt.tangentAngle)
                    val rightY = cos(pt.tangentAngle)
                    val peerLat = (peer.x - pt.x) * rightX + (peer.y - pt.y) * rightY
                    val px = x1 + (peerLat / (pt.width * 0.5f)) * hw1
                    VehicleRenderer.drawVehicle3DRear(
                        scope = this,
                        vehicleId = peer.vehicleId,
                        mods = peer.mods,
                        cx = px,
                        groundY = y1,
                        scale = (p * 1.35f).coerceIn(0.18f, 1.35f),
                        brakeOn = peer.brakeLight,
                        lightsOn = timeOfDay != TimeOfDay.DAYLIGHT
                    )
                }
            }
        }

        // 5. Headlight & LED Bar cone on road at Twilight/Night
        if (state.headlightOn && timeOfDay == TimeOfDay.TWILIGHT_NIGHT) {
            val cone = Path().apply {
                moveTo(w * 0.34f, h * 0.78f)
                lineTo(w * 0.14f, horizonY + 12f)
                lineTo(w * 0.86f, horizonY + 12f)
                lineTo(w * 0.66f, h * 0.78f)
                close()
            }
            val boost = if (engine.mods.ledLightBar) 0.28f else 0.18f
            drawPath(
                path = cone,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFEF3C7).copy(alpha = 0.04f), Color(0xFFFEF3C7).copy(alpha = boost)),
                    startY = horizonY,
                    endY = h * 0.8f
                )
            )
        }

        // 6. Swirling dust / mud / water / smoke particles behind rear wheels
        for (pt in engine.particles) {
            val lifeT = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val dx = pt.x - state.x
            val dy = pt.y - state.y
            val relFwd = dx * cos(state.heading) + dy * sin(state.heading)
            val relRight = dx * (-sin(state.heading)) + dy * cos(state.heading)
            if (relFwd > -12f && relFwd < 4f) {
                val pColor = when (pt.kind) {
                    ParticleKind.DUST -> Color(0xFFCBB292)
                    ParticleKind.MUD -> Color(0xFF6B4423)
                    ParticleKind.WATER -> Color(0xFF93C5FD)
                    ParticleKind.SMOKE -> Color(0xFFE2E8F0)
                    ParticleKind.EXHAUST -> Color(0xFF64748B)
                }.copy(alpha = (1f - lifeT) * 0.45f)
                val sx = w * 0.5f + relRight * w * 0.11f + shakeX
                val sy = h * 0.81f - pt.z * 8f + (relFwd + 3f) * 8f
                drawCircle(pColor, radius = pt.size * 18f, center = Offset(sx, sy))
            }
        }

        // 7. Player Vehicle (Chase 3D Rear) OR Hood Cockpit View
        if (hoodMode) {
            val hoodColor = engine.mods.paint.color
            val hoodY = h * 0.72f + state.suspensionBounce * 55f
            val hoodPath = Path().apply {
                moveTo(w * 0.06f, h + 10f)
                lineTo(w * 0.20f, hoodY)
                lineTo(w * 0.80f, hoodY)
                lineTo(w * 0.94f, h + 10f)
                close()
            }
            drawPath(
                hoodPath,
                brush = Brush.verticalGradient(
                    colors = listOf(hoodColor.copy(alpha = 0.96f), Color(0xFF0F141A)),
                    startY = hoodY,
                    endY = h
                )
            )
            // Center hood crease line
            drawLine(
                color = Color.White.copy(alpha = 0.20f),
                start = Offset(w * 0.5f, hoodY + 4f),
                end = Offset(w * 0.5f, h),
                strokeWidth = 3f
            )
            // Dashboard top lip
            drawRect(Color(0xFF0E1216), Offset(0f, h * 0.86f), Size(w, h * 0.15f))
            // Snorkel peeking out right A-pillar if installed
            if (engine.mods.snorkel) {
                drawLine(Color(0xFF111827), Offset(w * 0.92f, 0f), Offset(w * 0.86f, h * 0.86f), strokeWidth = 22f)
            }
        } else {
            val blinkOn = (animTimeSec * 2.5f).toInt() % 2 == 0
            val carScale = (w / 420f).coerceIn(0.82f, 1.38f)
            VehicleRenderer.drawVehicle3DRear(
                scope = this,
                vehicleId = engine.vehicleId,
                mods = engine.mods,
                cx = w * 0.5f + shakeX * 0.6f,
                groundY = h * 0.835f,
                scale = carScale,
                bodyRollRad = state.bodyRollRad,
                bodyPitchRad = state.bodyPitchRad,
                bouncePx = state.suspensionBounce * 65f,
                brakeOn = state.brakeLightOn,
                reverseOn = state.reverseLightOn,
                lightsOn = state.headlightOn,
                hazardOn = state.hazardOn,
                blinkOn = blinkOn
            )
        }

        // 8. Speed Lines at high velocity
        if (state.speedKmh > 82f) {
            val intensity = ((state.speedKmh - 82f) / 70f).coerceIn(0f, 0.35f)
            for (i in 0 until 8) {
                val angle = i * (PI.toFloat() / 4f) + animTimeSec * 3f
                val sx = w * 0.5f + cos(angle) * w * 0.42f
                val sy = h * 0.42f + sin(angle) * h * 0.35f
                drawLine(
                    color = Color.White.copy(alpha = intensity * 0.5f),
                    start = Offset(sx, sy),
                    end = Offset(sx + cos(angle) * 55f, sy + sin(angle) * 35f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
        }
    }

    private fun DrawScope.drawMountainRange(
        w: Float,
        baseY: Float,
        scrollPx: Float,
        heightScale: Float,
        color: Color,
        snowColor: Color,
        frequency: Float,
        phase: Float
    ) {
        val step = 18f
        val path = Path().apply { moveTo(0f, baseY) }
        val snowPath = Path()
        var x = 0f
        while (x <= w + step) {
            val wx = x + scrollPx
            val peak = abs(sin(wx * frequency + phase)) * 0.65f +
                abs(sin(wx * frequency * 2.3f + phase * 1.7f)) * 0.35f
            val sharpness = peak * peak
            val py = baseY - sharpness * heightScale
            path.lineTo(x, py)
            if (sharpness > 0.48f) {
                if (snowPath.isEmpty) snowPath.moveTo(x, py + 12f)
                snowPath.lineTo(x, py)
            }
            x += step
        }
        path.lineTo(w, baseY)
        path.close()
        drawPath(path, color)

        // Crisp sunlit snow caps
        val capPath = Path()
        x = 0f
        while (x <= w + step) {
            val wx = x + scrollPx
            val peak = abs(sin(wx * frequency + phase)) * 0.65f +
                abs(sin(wx * frequency * 2.3f + phase * 1.7f)) * 0.35f
            val sharpness = peak * peak
            val py = baseY - sharpness * heightScale
            if (sharpness > 0.55f) {
                capPath.moveTo(x - 16f, py + 24f)
                capPath.lineTo(x, py)
                capPath.lineTo(x + 14f, py + 22f)
                capPath.close()
            }
            x += 22f
        }
        drawPath(capPath, snowColor.copy(alpha = 0.85f))
    }

    private fun DrawScope.drawHillLayer(
        w: Float,
        baseY: Float,
        scrollPx: Float,
        amp: Float,
        color: Color,
        phase: Float
    ) {
        val path = Path().apply { moveTo(0f, baseY) }
        var x = 0f
        while (x <= w + 24f) {
            val wx = x + scrollPx
            val y = baseY - (0.5f + 0.5f * sin(wx * 0.008f + phase)) * amp -
                (0.25f * sin(wx * 0.021f)) * amp
            path.lineTo(x, y)
            x += 20f
        }
        path.lineTo(w, baseY)
        path.close()
        drawPath(path, color)
    }

    private fun DrawScope.drawQuad(
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
        color: Color
    ) {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
            lineTo(x3, y3)
            lineTo(x4, y4)
            close()
        }
        drawPath(path, color)
    }
}
