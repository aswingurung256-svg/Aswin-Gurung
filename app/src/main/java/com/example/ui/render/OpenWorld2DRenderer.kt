package com.example.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.MapId
import com.example.data.SurfaceType
import com.example.data.TimeOfDay
import com.example.engine.ParticleKind
import com.example.engine.PhysicsEngine
import com.example.engine.RemoteVehicleState
import com.example.engine.SceneryKind
import kotlin.math.PI
import kotlin.math.sin

/**
 * Seamless Open World 2D free-roam top-down renderer + crisp tactical Mini-Map renderer.
 */
object OpenWorld2DRenderer {

    fun render(
        scope: DrawScope,
        engine: PhysicsEngine,
        remotePeers: List<RemoteVehicleState>,
        timeOfDay: TimeOfDay,
        animTimeSec: Float
    ) = with(scope) {
        val w = size.width
        val h = size.height
        val state = engine.state
        val map = engine.map
        val pxPerM = (w.coerceAtMost(h) / 56f).coerceIn(5.5f, 12f)

        val bg = when {
            map.mapId == MapId.CITY_ROADS && timeOfDay == TimeOfDay.TWILIGHT_NIGHT -> Color(0xFF192028)
            map.mapId == MapId.CITY_ROADS -> Color(0xFF2B352D)
            timeOfDay == TimeOfDay.TWILIGHT_NIGHT -> Color(0xFF142118)
            else -> Color(0xFF2F5329)
        }
        drawRect(bg)

        val camAngleDeg = -(state.heading * (180f / PI.toFloat())) - 90f
        withTransform({
            translate(w * 0.5f, h * 0.56f)
            rotate(camAngleDeg, pivot = Offset.Zero)
            translate(-state.x * pxPerM, -state.y * pxPerM)
        }) {
            // Subtle contour field grid for spatial velocity sensation
            val gridStep = 40f * pxPerM
            val startX = ((state.x * pxPerM - 900f) / gridStep).toInt() * gridStep
            val startY = ((state.y * pxPerM - 900f) / gridStep).toInt() * gridStep
            var gx = startX
            while (gx < state.x * pxPerM + 900f) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(gx, state.y * pxPerM - 900f), Offset(gx, state.y * pxPerM + 900f), strokeWidth = 2f)
                gx += gridStep
            }
            var gy = startY
            while (gy < state.y * pxPerM + 900f) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(state.x * pxPerM - 900f, gy), Offset(state.x * pxPerM + 900f, gy), strokeWidth = 2f)
                gy += gridStep
            }

            // River canyon strip if present
            map.riverCenterY?.let { ry ->
                drawRect(
                    color = Color(0xFF0E7490).copy(alpha = 0.72f),
                    topLeft = Offset(map.worldMinX * pxPerM, (ry - map.riverHalfWidth) * pxPerM),
                    size = Size((map.worldMaxX - map.worldMinX) * pxPerM, map.riverHalfWidth * 2f * pxPerM)
                )
            }

            // Mud puddles & stream ford zones
            for (z in map.mudZones) {
                drawOval(
                    color = if (z.isWater) Color(0xFF0284C7).copy(alpha = 0.55f) else Color(0xFF5C4028).copy(alpha = 0.85f),
                    topLeft = Offset((z.x - z.radiusX) * pxPerM, (z.y - z.radiusY) * pxPerM),
                    size = Size(z.radiusX * 2f * pxPerM, z.radiusY * 2f * pxPerM)
                )
            }

            // Road segments (shoulder + surface + dashes)
            val pts = map.roadPoints
            for (i in pts.indices) {
                val p1 = pts[i]
                val p2 = pts[(i + 1) % pts.size]
                val sWidth = (p1.width + 2.5f) * pxPerM
                val rWidth = p1.width * pxPerM
                val roadCol = when (p1.surface) {
                    SurfaceType.ASPHALT -> Color(0xFF282E38)
                    SurfaceType.GRAVEL -> Color(0xFF8C735B)
                    SurfaceType.MUD -> Color(0xFF5C4028)
                    SurfaceType.BRIDGE_PLANKS -> Color(0xFF7C5A38)
                    SurfaceType.WATER_SPLASH -> Color(0xFF287294)
                    SurfaceType.GRASS -> Color(0xFF426A35)
                }
                val start = Offset(p1.x * pxPerM, p1.y * pxPerM)
                val end = Offset(p2.x * pxPerM, p2.y * pxPerM)
                drawLine(Color(0xFF1F242C).copy(alpha = 0.55f), start, end, strokeWidth = sWidth, cap = StrokeCap.Round)
                drawLine(roadCol, start, end, strokeWidth = rWidth, cap = StrokeCap.Round)
                if (p1.surface == SurfaceType.ASPHALT && i % 2 == 0) {
                    drawLine(Color(0xFFFDE68A).copy(alpha = 0.7f), start, end, strokeWidth = 2.2f)
                }
                if (p1.hasPrayerFlags) {
                    val dx = -sin(p1.tangentAngle) * p1.width * 0.55f * pxPerM
                    val dy = kotlin.math.cos(p1.tangentAngle) * p1.width * 0.55f * pxPerM
                    drawLine(
                        color = Color(0xFFF59E0B),
                        start = Offset(p1.x * pxPerM - dx, p1.y * pxPerM - dy),
                        end = Offset(p1.x * pxPerM + dx, p1.y * pxPerM + dy),
                        strokeWidth = 3f
                    )
                }
            }

            // Tire skid marks
            for (skid in engine.skidMarks) {
                drawLine(
                    color = (if (skid.isMud) Color(0xFF3A2615) else Color(0xFF0A0D12)).copy(alpha = skid.alpha),
                    start = Offset(skid.x1 * pxPerM, skid.y1 * pxPerM),
                    end = Offset(skid.x2 * pxPerM, skid.y2 * pxPerM),
                    strokeWidth = 3.2f
                )
            }

            // Active Checkpoint pulsing halo
            val gate = map.checkpoints.getOrNull(state.nextCheckpointIdx)
            if (gate != null) {
                val pulse = 1f + 0.14f * sin(animTimeSec * 4.5f)
                drawCircle(
                    color = Color(0xFFF59E0B).copy(alpha = 0.35f),
                    radius = gate.radius * pxPerM * pulse,
                    center = Offset(gate.x * pxPerM, gate.y * pxPerM),
                    style = Stroke(width = 5f)
                )
                drawCircle(
                    color = Color(0xFF14B8A6).copy(alpha = 0.16f),
                    radius = gate.radius * pxPerM,
                    center = Offset(gate.x * pxPerM, gate.y * pxPerM)
                )
            }

            // Scenery (trees, stone houses, city pagoda buildings)
            for (obj in map.scenery) {
                val ox = obj.x * pxPerM
                val oy = obj.y * pxPerM
                if (kotlin.math.abs(ox - state.x * pxPerM) > w && kotlin.math.abs(oy - state.y * pxPerM) > h) continue
                when (obj.kind) {
                    SceneryKind.PINE_TREE -> {
                        drawCircle(Color(0xFF143827), 5.2f * obj.scale * pxPerM, Offset(ox, oy))
                        drawCircle(Color(0xFF1F5438), 3.4f * obj.scale * pxPerM, Offset(ox, oy))
                    }
                    SceneryKind.RHODODENDRON -> {
                        drawCircle(Color(0xFF1F4F2B), 4.6f * obj.scale * pxPerM, Offset(ox, oy))
                        drawCircle(Color(0xFFE11D48), 2.1f * obj.scale * pxPerM, Offset(ox, oy))
                    }
                    SceneryKind.STONE_HOUSE -> {
                        val s = 8.5f * obj.scale * pxPerM
                        drawRect(Color(0xFF9A3412), Offset(ox - s * 0.5f, oy - s * 0.4f), Size(s, s * 0.8f))
                        drawLine(Color(0xFF7C2D12), Offset(ox - s * 0.5f, oy), Offset(ox + s * 0.5f, oy), strokeWidth = 2f)
                    }
                    SceneryKind.CITY_BUILDING -> {
                        val s = 13f * obj.scale * pxPerM
                        drawRect(Color(0xFF5C3A31), Offset(ox - s * 0.5f, oy - s * 0.45f), Size(s, s * 0.9f))
                        drawRect(Color(0xFF3E2620), Offset(ox - s * 0.4f, oy - s * 0.35f), Size(s * 0.8f, s * 0.7f))
                    }
                    SceneryKind.PAGODA_TEMPLE -> {
                        val s = 22f * pxPerM
                        drawRect(Color(0xFFB45309), Offset(ox - s * 0.5f, oy - s * 0.5f), Size(s, s))
                        drawRect(Color(0xFF7C2D12), Offset(ox - s * 0.34f, oy - s * 0.34f), Size(s * 0.68f, s * 0.68f))
                        drawCircle(Color(0xFFFBBF24), 4.5f * pxPerM, Offset(ox, oy))
                    }
                    SceneryKind.BOULDER -> drawCircle(Color(0xFF64748B), 2.8f * obj.scale * pxPerM, Offset(ox, oy))
                    SceneryKind.STREET_LAMP -> drawCircle(Color(0xFFFDE68A).copy(alpha = 0.55f), 2.2f * pxPerM, Offset(ox, oy))
                    else -> Unit
                }
            }

            // World particles
            for (pt in engine.particles) {
                val c = when (pt.kind) {
                    ParticleKind.DUST -> Color(0xFFCBB292)
                    ParticleKind.MUD -> Color(0xFF6B4423)
                    ParticleKind.WATER -> Color(0xFF93C5FD)
                    ParticleKind.SMOKE -> Color(0xFFE2E8F0)
                    ParticleKind.EXHAUST -> Color(0xFF64748B)
                }.copy(alpha = (1f - pt.life / pt.maxLife).coerceIn(0f, 1f) * 0.55f)
                drawCircle(c, pt.size * pxPerM * 0.8f, Offset(pt.x * pxPerM, pt.y * pxPerM))
            }

            // AI & Remote Cross-Platform Players
            for (peer in engine.aiVehicles) {
                VehicleRenderer.drawVehicleTopDown(
                    scope = this,
                    vehicleId = peer.vehicleId,
                    mods = peer.mods,
                    cx = peer.x * pxPerM,
                    cy = peer.y * pxPerM,
                    headingRad = peer.heading,
                    steerRad = peer.steerAngle,
                    pxPerMeter = pxPerM,
                    brakeOn = peer.brakeLight
                )
            }
            for (peer in remotePeers) {
                VehicleRenderer.drawVehicleTopDown(
                    scope = this,
                    vehicleId = peer.vehicleId,
                    mods = peer.mods,
                    cx = peer.x * pxPerM,
                    cy = peer.y * pxPerM,
                    headingRad = peer.heading,
                    steerRad = peer.steerAngle,
                    pxPerMeter = pxPerM,
                    brakeOn = peer.brakeLight
                )
            }

            // Player Vehicle
            VehicleRenderer.drawVehicleTopDown(
                scope = this,
                vehicleId = engine.vehicleId,
                mods = engine.mods,
                cx = state.x * pxPerM,
                cy = state.y * pxPerM,
                headingRad = state.heading,
                steerRad = state.steerAngleRad,
                pxPerMeter = pxPerM,
                brakeOn = state.brakeLightOn,
                lightsOn = state.headlightOn
            )
        }
    }

    fun renderMiniMap(
        scope: DrawScope,
        engine: PhysicsEngine,
        remotePeers: List<RemoteVehicleState>
    ) = with(scope) {
        val w = size.width
        val h = size.height
        val map = engine.map
        val rangeX = (map.worldMaxX - map.worldMinX).coerceAtLeast(100f)
        val rangeY = (map.worldMaxY - map.worldMinY).coerceAtLeast(100f)
        val scale = (w.coerceAtMost(h) * 0.88f) / rangeX.coerceAtLeast(rangeY)
        val midX = (map.worldMinX + map.worldMaxX) * 0.5f
        val midY = (map.worldMinY + map.worldMaxY) * 0.5f
        fun toX(wx: Float) = w * 0.5f + (wx - midX) * scale
        fun toY(wy: Float) = h * 0.5f + (wy - midY) * scale

        drawRect(Color(0xFF0E1216).copy(alpha = 0.84f))

        // Track loop path
        val path = Path()
        map.roadPoints.forEachIndexed { idx, p ->
            if (idx == 0) path.moveTo(toX(p.x), toY(p.y))
            else if (idx % 2 == 0) path.lineTo(toX(p.x), toY(p.y))
        }
        path.close()
        drawPath(
            path = path,
            color = Color(0xFF64748B),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Next checkpoint dot
        map.checkpoints.getOrNull(engine.state.nextCheckpointIdx)?.let { gate ->
            drawCircle(Color(0xFFF59E0B), radius = 4.5f, center = Offset(toX(gate.x), toY(gate.y)))
        }

        // AI dots
        for (ai in engine.aiVehicles) {
            drawCircle(Color(0xFFA78BFA), radius = 3.2f, center = Offset(toX(ai.x), toY(ai.y)))
        }
        // Remote peer dots (Android green / iOS cyan)
        for (peer in remotePeers) {
            val dotColor = if (peer.platform.equals("ios", ignoreCase = true)) Color(0xFF38BDF8) else Color(0xFF34D399)
            drawCircle(dotColor, radius = 4.0f, center = Offset(toX(peer.x), toY(peer.y)))
        }
        // Player dot
        drawCircle(Color(0xFF14B8A6), radius = 5.2f, center = Offset(toX(engine.state.x), toY(engine.state.y)))
        drawCircle(Color.White, radius = 2.4f, center = Offset(toX(engine.state.x), toY(engine.state.y)))
    }
}
