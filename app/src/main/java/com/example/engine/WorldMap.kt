package com.example.engine

import com.example.data.MapId
import com.example.data.SurfaceType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class RoadPoint(
    val x: Float,
    val y: Float,
    val z: Float,         // elevation in meters
    val width: Float,
    val surface: SurfaceType,
    val tangentAngle: Float,
    val curvature: Float, // signed rad/m
    val distFromStart: Float,
    val hasCrosswalk: Boolean = false,
    val hasPrayerFlags: Boolean = false,
    val isBridge: Boolean = false
)

enum class SceneryKind {
    PINE_TREE,
    RHODODENDRON,
    STONE_HOUSE,
    TEA_STALL,
    CITY_BUILDING,
    PAGODA_TEMPLE,
    STREET_LAMP,
    BOULDER,
    PRAYER_POLE,
    CHAUTARA_WALL,
    SIGNPOST
}

data class SceneryObject(
    val x: Float,
    val y: Float,
    val z: Float,
    val kind: SceneryKind,
    val scale: Float,
    val rotation: Float,
    val tintIndex: Int
)

data class MudZone(
    val x: Float,
    val y: Float,
    val radiusX: Float,
    val radiusY: Float,
    val isWater: Boolean
)

data class CheckpointGate(
    val index: Int,
    val x: Float,
    val y: Float,
    val angle: Float,
    val radius: Float
)

data class RoadSample(
    val nearestIndex: Int,
    val point: RoadPoint,
    val distToCenter: Float,
    val lateralOffset: Float, // +right, -left
    val onRoad: Boolean,
    val surface: SurfaceType,
    val elevation: Float
)

class WorldMapData(
    val mapId: MapId,
    val roadPoints: List<RoadPoint>,
    val totalLengthM: Float,
    val scenery: List<SceneryObject>,
    val mudZones: List<MudZone>,
    val checkpoints: List<CheckpointGate>,
    val worldMinX: Float,
    val worldMaxX: Float,
    val worldMinY: Float,
    val worldMaxY: Float,
    val riverCenterY: Float?,
    val riverHalfWidth: Float
) {
    fun sampleRoad(x: Float, y: Float, hintIndex: Int = -1): RoadSample {
        var bestIdx = 0
        var bestDistSq = Float.MAX_VALUE
        val count = roadPoints.size

        if (hintIndex in 0 until count) {
            // Fast local search window first
            for (offset in -24..24) {
                val i = ((hintIndex + offset) % count + count) % count
                val p = roadPoints[i]
                val dx = x - p.x
                val dy = y - p.y
                val dSq = dx * dx + dy * dy
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = i
                }
            }
        }

        // Fallback full scan if far from hint
        if (bestDistSq > 70f * 70f) {
            for (i in 0 until count) {
                val p = roadPoints[i]
                val dx = x - p.x
                val dy = y - p.y
                val dSq = dx * dx + dy * dy
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = i
                }
            }
        }

        val p = roadPoints[bestIdx]
        val dist = sqrt(bestDistSq)
        val rightX = -sin(p.tangentAngle)
        val rightY = cos(p.tangentAngle)
        val lateral = (x - p.x) * rightX + (y - p.y) * rightY
        val halfW = p.width * 0.5f
        val onRoad = dist <= halfW

        // Determine actual surface (checking water & mud puddles first)
        var surface = if (onRoad) p.surface else {
            if (mapId == MapId.CITY_ROADS) SurfaceType.GRASS else SurfaceType.GRASS
        }
        if (!onRoad && dist < halfW + 4.5f && p.surface == SurfaceType.ASPHALT) {
            surface = SurfaceType.GRAVEL
        }
        for (zone in mudZones) {
            val dx = (x - zone.x) / zone.radiusX
            val dy = (y - zone.y) / zone.radiusY
            if (dx * dx + dy * dy <= 1f) {
                surface = if (zone.isWater) SurfaceType.WATER_SPLASH else SurfaceType.MUD
                break
            }
        }

        val elevation = p.z + if (onRoad) 0f else (sin(x * 0.02f) * cos(y * 0.02f) * 0.6f)
        return RoadSample(
            nearestIndex = bestIdx,
            point = p,
            distToCenter = dist,
            lateralOffset = lateral,
            onRoad = onRoad,
            surface = surface,
            elevation = elevation
        )
    }

    fun getPointByDistance(distM: Float): RoadPoint {
        val wrapped = ((distM % totalLengthM) + totalLengthM) % totalLengthM
        var low = 0
        var high = roadPoints.lastIndex
        while (low < high) {
            val mid = (low + high) / 2
            if (roadPoints[mid].distFromStart < wrapped) low = mid + 1 else high = mid
        }
        return roadPoints[low]
    }
}

object WorldMapBuilder {

    private data class ControlNode(
        val x: Float,
        val y: Float,
        val z: Float,
        val width: Float,
        val surface: SurfaceType,
        val bridge: Boolean = false
    )

    private val cache = mutableMapOf<MapId, WorldMapData>()

    fun getMap(mapId: MapId): WorldMapData = cache.getOrPut(mapId) { build(mapId) }

    private fun build(mapId: MapId): WorldMapData {
        val controls = when (mapId) {
            MapId.CITY_ROADS -> cityControlNodes()
            MapId.NEPALI_VILLAGE -> villageControlNodes()
            MapId.OPEN_VALLEY_COMBINED -> combinedValleyNodes()
        }

        val rawPoints = interpolateClosedCatmullRom(controls, samplesPerSegment = 14)
        val n = rawPoints.size

        // Compute arc length, tangents, curvature, landmarks
        var cumDist = 0f
        val roadPoints = ArrayList<RoadPoint>(n)
        for (i in 0 until n) {
            val prev = rawPoints[(i - 1 + n) % n]
            val cur = rawPoints[i]
            val next = rawPoints[(i + 1) % n]
            if (i > 0) {
                cumDist += hypot(cur.x - prev.x, cur.y - prev.y)
            }
            val dx = next.x - prev.x
            val dy = next.y - prev.y
            val tangent = atan2(dy, dx)
            val prevAng = atan2(cur.y - prev.y, cur.x - prev.x)
            val nextAng = atan2(next.y - cur.y, next.x - cur.x)
            val dAng = normalizeAngle(nextAng - prevAng)
            val segLen = hypot(next.x - cur.x, next.y - cur.y).coerceAtLeast(1f)
            val curvature = (dAng / segLen).coerceIn(-0.08f, 0.08f)

            val hasCrosswalk = cur.surface == SurfaceType.ASPHALT && (i % 34 == 8)
            val hasPrayerFlags = cur.surface != SurfaceType.ASPHALT && (i % 26 == 5)
            roadPoints.add(
                RoadPoint(
                    x = cur.x,
                    y = cur.y,
                    z = cur.z,
                    width = cur.width,
                    surface = cur.surface,
                    tangentAngle = tangent,
                    curvature = curvature,
                    distFromStart = cumDist,
                    hasCrosswalk = hasCrosswalk,
                    hasPrayerFlags = hasPrayerFlags,
                    isBridge = cur.bridge
                )
            )
        }
        val last = rawPoints.last()
        val first = rawPoints.first()
        val totalLen = cumDist + hypot(first.x - last.x, first.y - last.y)

        // Generate mud puddles & river crossings
        val mudZones = mutableListOf<MudZone>()
        when (mapId) {
            MapId.CITY_ROADS -> {
                // One small gravel/wet puddle construction zone shortcut
                mudZones.add(MudZone(-140f, 180f, 22f, 12f, false))
            }
            MapId.NEPALI_VILLAGE -> {
                for (i in roadPoints.indices step 36) {
                    val p = roadPoints[i]
                    if (p.surface == SurfaceType.MUD) {
                        mudZones.add(MudZone(p.x, p.y, 11f, 8f, false))
                    } else if (p.surface == SurfaceType.WATER_SPLASH) {
                        mudZones.add(MudZone(p.x, p.y, 16f, 11f, true))
                    }
                }
            }
            MapId.OPEN_VALLEY_COMBINED -> {
                for (i in roadPoints.indices step 38) {
                    val p = roadPoints[i]
                    if (p.surface == SurfaceType.MUD) {
                        mudZones.add(MudZone(p.x, p.y, 12f, 9f, false))
                    } else if (p.surface == SurfaceType.WATER_SPLASH) {
                        mudZones.add(MudZone(p.x, p.y, 18f, 12f, true))
                    }
                }
            }
        }

        // Populate rich roadside scenery (deterministic pseudo-random placement)
        val scenery = mutableListOf<SceneryObject>()
        var seed = when (mapId) {
            MapId.CITY_ROADS -> 104729L
            MapId.NEPALI_VILLAGE -> 223344L
            MapId.OPEN_VALLEY_COMBINED -> 887766L
        }
        fun nextRand(): Float {
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            return ((seed ushr 33) and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()
        }

        // Central plaza pagoda for City
        if (mapId == MapId.CITY_ROADS || mapId == MapId.OPEN_VALLEY_COMBINED) {
            val plazaY = if (mapId == MapId.CITY_ROADS) 0f else 310f
            scenery.add(SceneryObject(0f, plazaY, 0f, SceneryKind.PAGODA_TEMPLE, 1.8f, 0f, 0))
            scenery.add(SceneryObject(-45f, plazaY - 35f, 0f, SceneryKind.CITY_BUILDING, 1.2f, 0.2f, 1))
            scenery.add(SceneryObject(48f, plazaY + 25f, 0f, SceneryKind.CITY_BUILDING, 1.3f, -0.3f, 2))
        }

        for (i in 0 until n step 4) {
            val p = roadPoints[i]
            val rightX = -sin(p.tangentAngle)
            val rightY = cos(p.tangentAngle)

            for (side in listOf(-1f, 1f)) {
                val r = nextRand()
                val baseOffset = p.width * 0.5f + if (p.surface == SurfaceType.ASPHALT) 5.5f else 4.8f

                if (p.isBridge) continue

                if (p.surface == SurfaceType.ASPHALT) {
                    // Streetlamps every 8 samples
                    if (i % 8 == 0) {
                        scenery.add(
                            SceneryObject(
                                x = p.x + rightX * side * (p.width * 0.5f + 2.2f),
                                y = p.y + rightY * side * (p.width * 0.5f + 2.2f),
                                z = p.z,
                                kind = SceneryKind.STREET_LAMP,
                                scale = 1.0f,
                                rotation = p.tangentAngle,
                                tintIndex = 0
                            )
                        )
                    }
                    // City buildings & occasional trees
                    if (r < 0.58f && i % 8 == 4) {
                        scenery.add(
                            SceneryObject(
                                x = p.x + rightX * side * (baseOffset + 12f + nextRand() * 6f),
                                y = p.y + rightY * side * (baseOffset + 12f + nextRand() * 6f),
                                z = p.z,
                                kind = SceneryKind.CITY_BUILDING,
                                scale = 0.85f + nextRand() * 0.75f,
                                rotation = p.tangentAngle,
                                tintIndex = (nextRand() * 4).toInt()
                            )
                        )
                    } else if (r > 0.78f) {
                        scenery.add(
                            SceneryObject(
                                x = p.x + rightX * side * (baseOffset + 5f + nextRand() * 8f),
                                y = p.y + rightY * side * (baseOffset + 5f + nextRand() * 8f),
                                z = p.z,
                                kind = SceneryKind.PINE_TREE,
                                scale = 0.75f + nextRand() * 0.4f,
                                rotation = nextRand() * 6.28f,
                                tintIndex = (nextRand() * 3).toInt()
                            )
                        )
                    }
                } else {
                    // Off-road Nepali village & forest scenery
                    val offDist = baseOffset + 3.5f + nextRand() * 14f
                    val sx = p.x + rightX * side * offDist
                    val sy = p.y + rightY * side * offDist
                    when {
                        r < 0.36f -> scenery.add(SceneryObject(sx, sy, p.z, SceneryKind.PINE_TREE, 0.8f + nextRand() * 0.65f, nextRand() * 6.28f, (nextRand() * 3).toInt()))
                        r < 0.50f -> scenery.add(SceneryObject(sx, sy, p.z, SceneryKind.RHODODENDRON, 0.85f + nextRand() * 0.45f, nextRand() * 6.28f, (nextRand() * 2).toInt()))
                        r < 0.64f -> scenery.add(SceneryObject(p.x + rightX * side * (baseOffset + 9f), p.y + rightY * side * (baseOffset + 9f), p.z, SceneryKind.STONE_HOUSE, 0.9f + nextRand() * 0.45f, p.tangentAngle + (if (side > 0) 0f else PI.toFloat()), (nextRand() * 3).toInt()))
                        r < 0.72f -> scenery.add(SceneryObject(p.x + rightX * side * (baseOffset + 7f), p.y + rightY * side * (baseOffset + 7f), p.z, SceneryKind.TEA_STALL, 0.95f, p.tangentAngle, (nextRand() * 2).toInt()))
                        r < 0.84f -> scenery.add(SceneryObject(p.x + rightX * side * (baseOffset + 2.2f + nextRand() * 5f), p.y + rightY * side * (baseOffset + 2.2f + nextRand() * 5f), p.z, SceneryKind.BOULDER, 0.65f + nextRand() * 0.85f, nextRand() * 6.28f, 0))
                        r < 0.92f -> scenery.add(SceneryObject(p.x + rightX * side * (p.width * 0.5f + 1.8f), p.y + rightY * side * (p.width * 0.5f + 1.8f), p.z, SceneryKind.PRAYER_POLE, 1.0f, p.tangentAngle, (nextRand() * 5).toInt()))
                        else -> scenery.add(SceneryObject(p.x + rightX * side * (p.width * 0.5f + 3.2f), p.y + rightY * side * (p.width * 0.5f + 3.2f), p.z, SceneryKind.CHAUTARA_WALL, 1.0f, p.tangentAngle, 0))
                    }
                }
            }
        }

        // Checkpoints evenly spaced around the track (8 gates)
        val gateCount = 8
        val checkpoints = (0 until gateCount).map { idx ->
            val roadIdx = (idx * n / gateCount) % n
            val p = roadPoints[roadIdx]
            CheckpointGate(
                index = idx,
                x = p.x,
                y = p.y,
                angle = p.tangentAngle,
                radius = p.width * 0.78f
            )
        }

        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (p in roadPoints) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
        val pad = 180f

        return WorldMapData(
            mapId = mapId,
            roadPoints = roadPoints,
            totalLengthM = totalLen,
            scenery = scenery,
            mudZones = mudZones,
            checkpoints = checkpoints,
            worldMinX = minX - pad,
            worldMaxX = maxX + pad,
            worldMinY = minY - pad,
            worldMaxY = maxY + pad,
            riverCenterY = when (mapId) {
                MapId.NEPALI_VILLAGE -> 0f
                MapId.OPEN_VALLEY_COMBINED -> 0f
                MapId.CITY_ROADS -> null
            },
            riverHalfWidth = 22f
        )
    }

    private fun cityControlNodes(): List<ControlNode> = listOf(
        ControlNode(0f, 340f, 0f, 15.5f, SurfaceType.ASPHALT),
        ControlNode(230f, 330f, 1f, 15f, SurfaceType.ASPHALT),
        ControlNode(390f, 180f, 2f, 14.5f, SurfaceType.ASPHALT),
        ControlNode(360f, -60f, 1f, 15f, SurfaceType.ASPHALT),
        ControlNode(210f, -260f, 3f, 14.5f, SurfaceType.ASPHALT),
        ControlNode(10f, -340f, 2f, 15.5f, SurfaceType.ASPHALT),
        ControlNode(-220f, -290f, 1f, 14.5f, SurfaceType.ASPHALT),
        ControlNode(-360f, -120f, 0f, 15f, SurfaceType.ASPHALT),
        ControlNode(-380f, 110f, 1f, 14.5f, SurfaceType.ASPHALT),
        ControlNode(-240f, 290f, 0f, 15.5f, SurfaceType.ASPHALT)
    )

    private fun villageControlNodes(): List<ControlNode> = listOf(
        ControlNode(-260f, 340f, 0f, 11f, SurfaceType.GRAVEL),
        ControlNode(-40f, 360f, 6f, 10.5f, SurfaceType.GRAVEL),
        ControlNode(210f, 310f, 14f, 10f, SurfaceType.MUD),
        ControlNode(370f, 160f, 22f, 9.8f, SurfaceType.GRAVEL),
        ControlNode(310f, 0f, 12f, 9.2f, SurfaceType.BRIDGE_PLANKS, bridge = true),
        ControlNode(380f, -180f, 26f, 9.8f, SurfaceType.GRAVEL),
        ControlNode(190f, -350f, 38f, 10f, SurfaceType.MUD),
        ControlNode(-60f, -310f, 32f, 9.8f, SurfaceType.GRAVEL),
        ControlNode(-240f, -370f, 44f, 10f, SurfaceType.GRAVEL),
        ControlNode(-410f, -190f, 28f, 10f, SurfaceType.MUD),
        ControlNode(-310f, 0f, 8f, 11f, SurfaceType.WATER_SPLASH),
        ControlNode(-390f, 190f, 10f, 10.5f, SurfaceType.GRAVEL)
    )

    private fun combinedValleyNodes(): List<ControlNode> = listOf(
        // South Kathmandu City District (Asphalt)
        ControlNode(-120f, 540f, 0f, 15.5f, SurfaceType.ASPHALT),
        ControlNode(180f, 560f, 1f, 15.5f, SurfaceType.ASPHALT),
        ControlNode(430f, 430f, 2f, 14.5f, SurfaceType.ASPHALT),
        ControlNode(470f, 170f, 4f, 13f, SurfaceType.ASPHALT),
        // Canyon Bailey Bridge Crossing
        ControlNode(420f, 0f, 10f, 10f, SurfaceType.BRIDGE_PLANKS, bridge = true),
        // North Nepali Village Highlands (Gravel + Mud + Switchbacks)
        ControlNode(450f, -240f, 22f, 10.5f, SurfaceType.GRAVEL),
        ControlNode(290f, -490f, 34f, 10f, SurfaceType.MUD),
        ControlNode(20f, -420f, 30f, 10.5f, SurfaceType.GRAVEL),
        ControlNode(-220f, -560f, 44f, 10f, SurfaceType.GRAVEL),
        ControlNode(-470f, -360f, 32f, 10f, SurfaceType.MUD),
        // Mountain Stream Ford
        ControlNode(-430f, 0f, 7f, 11.5f, SurfaceType.WATER_SPLASH),
        // Transition back to City
        ControlNode(-460f, 280f, 4f, 12.5f, SurfaceType.GRAVEL),
        ControlNode(-340f, 480f, 1f, 14.5f, SurfaceType.ASPHALT)
    )

    private fun interpolateClosedCatmullRom(
        controls: List<ControlNode>,
        samplesPerSegment: Int
    ): List<ControlNode> {
        val result = ArrayList<ControlNode>(controls.size * samplesPerSegment)
        val n = controls.size
        for (i in 0 until n) {
            val p0 = controls[(i - 1 + n) % n]
            val p1 = controls[i]
            val p2 = controls[(i + 1) % n]
            val p3 = controls[(i + 2) % n]
            for (step in 0 until samplesPerSegment) {
                val t = step.toFloat() / samplesPerSegment
                val t2 = t * t
                val t3 = t2 * t
                val x = 0.5f * ((2f * p1.x) + (-p0.x + p2.x) * t +
                    (2f * p0.x - 5f * p1.x + 4f * p2.x - p3.x) * t2 +
                    (-p0.x + 3f * p1.x - 3f * p2.x + p3.x) * t3)
                val y = 0.5f * ((2f * p1.y) + (-p0.y + p2.y) * t +
                    (2f * p0.y - 5f * p1.y + 4f * p2.y - p3.y) * t2 +
                    (-p0.y + 3f * p1.y - 3f * p2.y + p3.y) * t3)
                val z = p1.z + (p2.z - p1.z) * t
                val w = p1.width + (p2.width - p1.width) * t
                result.add(ControlNode(x, y, z, w, p1.surface, p1.bridge && t < 0.85f))
            }
        }
        return result
    }

    fun normalizeAngle(a: Float): Float {
        var angle = a
        while (angle > PI) angle -= (2.0 * PI).toFloat()
        while (angle < -PI) angle += (2.0 * PI).toFloat()
        return angle
    }
}
