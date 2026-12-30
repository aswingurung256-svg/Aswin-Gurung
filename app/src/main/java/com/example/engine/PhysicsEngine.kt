package com.example.engine

import com.example.data.ComputedVehicleStats
import com.example.data.DriveTrainMode
import com.example.data.GameMode
import com.example.data.LiveryStyle
import com.example.data.SurfaceType
import com.example.data.TransmissionMode
import com.example.data.VehicleId
import com.example.data.VehicleModConfig
import com.example.data.VehiclePaint
import com.example.data.VehicleSpecsCalculator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

data class ControlInput(
    val steerInput: Float = 0f, // -1 (left) to +1 (right)
    val throttle: Float = 0f,   // 0..1
    val brake: Float = 0f,      // 0..1
    val handbrake: Boolean = false,
    val hornActive: Boolean = false
)

enum class ParticleKind { DUST, MUD, WATER, SMOKE, EXHAUST }

data class WorldParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var size: Float,
    var life: Float,
    var maxLife: Float,
    val kind: ParticleKind
)

data class SkidMark(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val isMud: Boolean,
    var alpha: Float
)

data class RemoteVehicleState(
    val id: String,
    val name: String,
    val platform: String, // "android", "ios", or "ai"
    val vehicleId: VehicleId,
    val mods: VehicleModConfig,
    var x: Float,
    var y: Float,
    var z: Float,
    var heading: Float,
    var speedKmh: Float,
    var steerAngle: Float,
    var brakeLight: Boolean,
    var hornActive: Boolean,
    var roadIndex: Int = 0,
    var roadDist: Float = 0f,
    var targetLaneOffset: Float = 0f,
    var targetSpeedMs: Float = 18f,
    var lapProgress: Float = 0f,
    var lastUpdateMs: Long = System.currentTimeMillis()
)

data class VehiclePhysicsState(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var heading: Float = 0f,       // radians, 0 = +X
    var angularVel: Float = 0f,
    var steerAngleRad: Float = 0f,
    var wheelSpinRad: Float = 0f,
    var speedMs: Float = 0f,
    var speedKmh: Float = 0f,
    var lateralSlip: Float = 0f,
    var engineRpm: Float = 850f,
    var gear: Int = 1,             // -1 = R, 0 = N, 1..5 = forward
    var driveTrainMode: DriveTrainMode = DriveTrainMode.TWO_HI,
    var bodyRollRad: Float = 0f,
    var bodyPitchRad: Float = 0f,
    var suspensionBounce: Float = 0f,
    var suspensionVel: Float = 0f,
    var surface: SurfaceType = SurfaceType.ASPHALT,
    var roadSampleIndex: Int = 0,
    var roadLateralOffset: Float = 0f,
    var onRoad: Boolean = true,
    var headlightOn: Boolean = true,
    var brakeLightOn: Boolean = false,
    var reverseLightOn: Boolean = false,
    var hazardOn: Boolean = false,
    var hornOn: Boolean = false,
    var driftScoreActive: Float = 0f,
    var driftBannerTimer: Float = 0f,
    var distanceMeters: Float = 0f,
    var totalCoinsSession: Int = 0,
    var shiftCooldown: Float = 0f,
    var lapCount: Int = 1,
    var totalLaps: Int = 2,
    var nextCheckpointIdx: Int = 1,
    var raceElapsedSec: Float = 0f,
    var raceFinished: Boolean = false,
    var racePosition: Int = 1,
    var totalRacers: Int = 1,
    var impactShake: Float = 0f,
    var rpmRedlineFlash: Boolean = false,
    var damagePct: Float = 0f
)

data class HudSnapshot(
    val speedKmh: Int = 0,
    val rpm: Int = 850,
    val maxRpm: Int = 4600,
    val redlineRpm: Int = 4200,
    val gearLabel: String = "1",
    val driveTrain: DriveTrainMode = DriveTrainMode.TWO_HI,
    val surface: SurfaceType = SurfaceType.ASPHALT,
    val headingDeg: Int = 0,
    val elevationM: Int = 0,
    val raceTimeSec: Float = 0f,
    val checkpointIndex: Int = 0,
    val totalCheckpoints: Int = 8,
    val lap: Int = 1,
    val totalLaps: Int = 2,
    val position: Int = 1,
    val totalRacers: Int = 1,
    val coinsEarned: Int = 0,
    val distanceKm: Float = 0f,
    val driftBonusText: String? = null,
    val onRoad: Boolean = true,
    val headlightOn: Boolean = true,
    val hazardOn: Boolean = false,
    val raceFinished: Boolean = false,
    val rpmFlash: Boolean = false,
    val slipWarning: Boolean = false,
    val damagePct: Int = 0
)

class PhysicsEngine(
    val map: WorldMapData,
    val vehicleId: VehicleId,
    val mods: VehicleModConfig,
    val mode: GameMode,
    val transmissionMode: TransmissionMode
) {
    val stats: ComputedVehicleStats = VehicleSpecsCalculator.compute(vehicleId, mods)
    val state = VehiclePhysicsState()
    val aiVehicles = mutableListOf<RemoteVehicleState>()
    val particles = ArrayList<WorldParticle>(160)
    val skidMarks = ArrayList<SkidMark>(200)

    private var lastWheelLeftX = 0f
    private var lastWheelLeftY = 0f
    private var lastWheelRightX = 0f
    private var lastWheelRightY = 0f
    private var hasPrevWheel = false
    private var particleAccum = 0f
    private var bumpTime = 0f
    private var coinAccum = 0f
    private var driftCoinCooldown = 0f
    private var hudDriftText: String? = null
    private var hudElapsed = 0f

    init {
        resetPlayerToRoad(0)
        spawnAiRivals()
    }

    fun resetPlayerToRoad(roadIdx: Int = state.roadSampleIndex) {
        val safeIdx = ((roadIdx % map.roadPoints.size) + map.roadPoints.size) % map.roadPoints.size
        val p = map.roadPoints[safeIdx]
        state.x = p.x
        state.y = p.y
        state.z = p.z
        state.heading = p.tangentAngle
        state.vx = 0f
        state.vy = 0f
        state.angularVel = 0f
        state.speedMs = 0f
        state.speedKmh = 0f
        state.steerAngleRad = 0f
        state.bodyRollRad = 0f
        state.bodyPitchRad = 0f
        state.suspensionBounce = 0f
        state.suspensionVel = 0f
        state.engineRpm = 900f
        state.gear = 1
        state.roadSampleIndex = safeIdx
        state.surface = p.surface
        state.onRoad = true
        state.impactShake = 0f
        hasPrevWheel = false
    }

    fun toggleDriveTrain() {
        if (!vehicleId.supportsFourWd) return
        state.driveTrainMode = when (state.driveTrainMode) {
            DriveTrainMode.TWO_HI -> DriveTrainMode.FOUR_HI
            DriveTrainMode.FOUR_HI -> DriveTrainMode.FOUR_LO
            DriveTrainMode.FOUR_LO -> DriveTrainMode.TWO_HI
        }
    }

    fun shiftUp() {
        if (state.gear < 5) {
            state.gear = if (state.gear == -1) 0 else state.gear + 1
            state.shiftCooldown = 0.14f
        }
    }

    fun shiftDown() {
        if (state.gear > -1) {
            state.gear -= 1
            state.shiftCooldown = 0.14f
        }
    }

    fun toggleHeadlights() {
        state.headlightOn = !state.headlightOn
    }

    fun toggleHazard() {
        state.hazardOn = !state.hazardOn
    }

    fun repairVehicle() {
        state.damagePct = 0f
    }

    private fun spawnAiRivals() {
        aiVehicles.clear()
        val configs = listOf(
            Triple("ai_1", "Bikram (AI)", VehicleId.SCORPIO_S11),
            Triple("ai_2", "Pasang (AI)", VehicleId.BOLERO_CAMPER),
            Triple("ai_3", "Suman (AI)", VehicleId.OMNI_VAN),
            Triple("ai_4", "Dawa (AI)", VehicleId.SUMO_GOLD)
        )
        val paints = listOf(
            VehiclePaint.CRIMSON,
            VehiclePaint.WHITE,
            VehiclePaint.TAXI_GOLD,
            VehiclePaint.EVEREST_BLUE
        )
        val isRace = mode == GameMode.AI_RIVALS
        val startCount = if (mode == GameMode.LAN_MULTIPLAYER) 0 else configs.size

        for (i in 0 until startCount) {
            val (id, name, vid) = configs[i]
            val spawnDist = if (isRace) {
                (6f + i * 8f)
            } else {
                map.totalLengthM * ((i + 1).toFloat() / (startCount + 1))
            }
            val pt = map.getPointByDistance(spawnDist)
            val lane = if (i % 2 == 0) 2.8f else -2.8f
            val rightX = -sin(pt.tangentAngle)
            val rightY = cos(pt.tangentAngle)
            val aiMods = VehicleSpecsCalculator.defaultModFor(vid).copy(
                paintId = paints[i].id,
                livery = if (vid == VehicleId.OMNI_VAN) LiveryStyle.TAXI_STRIPE else LiveryStyle.OVERLAND
            )
            aiVehicles.add(
                RemoteVehicleState(
                    id = id,
                    name = name,
                    platform = "ai",
                    vehicleId = vid,
                    mods = aiMods,
                    x = pt.x + rightX * lane,
                    y = pt.y + rightY * lane,
                    z = pt.z,
                    heading = pt.tangentAngle,
                    speedKmh = 0f,
                    steerAngle = 0f,
                    brakeLight = false,
                    hornActive = false,
                    roadDist = spawnDist,
                    targetLaneOffset = lane,
                    targetSpeedMs = if (isRace) 15f + i * 2.1f else 11f + i * 2.0f
                )
            )
        }
    }

    fun step(dtRaw: Float, input: ControlInput, remotePeersCount: Int = 0) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        hudElapsed += dt
        val subSteps = 2
        val subDt = dt / subSteps

        for (s in 0 until subSteps) {
            stepVehiclePhysics(subDt, input)
        }
        updateAiVehicles(dt)
        updateParticlesAndSkids(dt, input)
        updateRaceLogic(dt, remotePeersCount)
    }

    private fun stepVehiclePhysics(dt: Float, input: ControlInput) {
        val sample = map.sampleRoad(state.x, state.y, state.roadSampleIndex)
        state.roadSampleIndex = sample.nearestIndex
        state.roadLateralOffset = sample.lateralOffset
        state.onRoad = sample.onRoad
        state.surface = sample.surface
        state.z = state.z + (sample.elevation - state.z) * (10f * dt).coerceAtMost(1f)

        // Smooth steering response scaled by vehicle speed & sensitivity
        val maxSteerRad = (0.62f * (1f - (state.speedKmh / 220f) * 0.42f)).coerceIn(0.28f, 0.65f)
        val targetSteer = (input.steerInput * mods.steeringSensitivity).coerceIn(-1f, 1f) * maxSteerRad
        val steerRate = 6.2f
        state.steerAngleRad += (targetSteer - state.steerAngleRad) * (steerRate * dt).coerceAtMost(1f)

        // Forward & right unit vectors
        val fx = cos(state.heading)
        val fy = sin(state.heading)
        val rx = -fy
        val ry = fx

        // Decompose velocity into body frame
        var vForward = state.vx * fx + state.vy * fy
        var vLateral = state.vx * rx + state.vy * ry

        val dtMode = if (vehicleId.supportsFourWd) state.driveTrainMode else DriveTrainMode.TWO_HI
        val isOffRoad = state.surface != SurfaceType.ASPHALT

        // Effective tire grip considering surface, lift kit, tires, PSI, 4WD, snorkel on stream
        var gripBase = if (isOffRoad) stats.offRoadGrip else stats.asphaltGrip
        gripBase *= state.surface.gripMultiplier
        if (isOffRoad) gripBase *= dtMode.offRoadMult
        if (state.surface == SurfaceType.WATER_SPLASH) {
            gripBase *= (0.75f + stats.waterResistance * 0.45f)
        }
        val maxTireForceN = stats.massKg * 9.81f * gripBase

        // Auto / Manual Transmission logic
        if (state.shiftCooldown > 0f) state.shiftCooldown -= dt
        val absSpeed = abs(vForward)

        var activeThrottle = input.throttle
        var activeBrake = input.brake

        if (transmissionMode == TransmissionMode.AUTO) {
            if (activeBrake > 0.15f && vForward < 0.8f && activeThrottle < 0.1f) {
                state.gear = -1 // Auto reverse
                activeThrottle = input.brake
                activeBrake = 0f
            } else if (state.gear == -1 && activeThrottle > 0.15f && vForward > -0.8f) {
                state.gear = 1
            } else if (state.gear >= 1) {
                val upSpeeds = floatArrayOf(0f, 9f, 16f, 24f, 33f, 999f)
                val downSpeeds = floatArrayOf(0f, 0f, 6.5f, 12.5f, 19.5f, 27.5f)
                if (state.shiftCooldown <= 0f && state.gear < 5 && vForward > upSpeeds[state.gear]) {
                    state.gear++
                    state.shiftCooldown = 0.22f
                } else if (state.shiftCooldown <= 0f && state.gear > 1 && vForward < downSpeeds[state.gear]) {
                    state.gear--
                    state.shiftCooldown = 0.22f
                }
            }
        }

        val gearRatio = vehicleId.gearRatios.getOrElse(state.gear + 1) { 1.0f }
        val wheelRadiusM = 0.36f + mods.liftKit.extraHeightM * 0.25f

        // Compute engine RPM
        val wheelRpm = (absSpeed / (2f * PI.toFloat() * wheelRadiusM)) * 60f
        val targetRpm = if (state.gear == 0) {
            850f + activeThrottle * (vehicleId.maxRpm - 1000f)
        } else {
            val coupled = wheelRpm * abs(gearRatio) * vehicleId.finalDrive * dtMode.torqueMult
            max(850f + activeThrottle * 650f, coupled)
        }
        state.engineRpm += (targetRpm.coerceIn(800f, vehicleId.maxRpm) - state.engineRpm) * (12f * dt).coerceAtMost(1f)
        state.rpmRedlineFlash = state.engineRpm >= vehicleId.redlineRpm

        // Engine torque curve peaking around 55% RPM
        val rpmNorm = (state.engineRpm / vehicleId.maxRpm).coerceIn(0f, 1f)
        val torqueCurve = 0.72f + 0.35f * sin(rpmNorm * PI.toFloat())
        val driveDir = if (state.gear == -1) -1f else 1f
        val maxSpeedMs = (stats.topSpeedKmh / 3.6f) * dtMode.maxSpeedMult *
            if (state.gear == -1) 0.34f else 1f

        var driveForce = 0f
        if (state.gear != 0 && state.shiftCooldown <= 0.05f && activeThrottle > 0.01f) {
            val gearMult = abs(gearRatio) * vehicleId.finalDrive * dtMode.torqueMult
            val wheelTorque = stats.torqueNm * torqueCurve * gearMult * 0.62f
            val limiter = if (absSpeed > maxSpeedMs) 0.0f else if (absSpeed > maxSpeedMs * 0.92f) 0.35f else 1f
            driveForce = (wheelTorque / wheelRadiusM) * activeThrottle * driveDir * limiter
            // Clamp drive force by traction
            driveForce = driveForce.coerceIn(-maxTireForceN * 0.92f, maxTireForceN * 0.92f)
        }

        // Braking force
        val brakeForceMag = if (activeBrake > 0.01f || input.handbrake) {
            val hand = if (input.handbrake) maxTireForceN * 1.15f else 0f
            val foot = maxTireForceN * 1.25f * activeBrake
            max(hand, foot)
        } else 0f

        // Aerodynamic drag + surface rolling resistance
        val aeroDrag = 0.5f * 1.225f * 0.95f * vForward * abs(vForward)
        val waterPenalty = if (state.surface == SurfaceType.WATER_SPLASH) (1.2f - stats.waterResistance) else 0f
        val rollingDrag = stats.massKg * 9.81f * 0.028f * (state.surface.dragFactor + waterPenalty) *
            mods.tireType.rollingDragMod * sign(vForward) * (absSpeed.coerceAtMost(2f) * 0.5f)
        val engineBrake = if (activeThrottle < 0.05f && absSpeed > 0.4f && state.gear != 0) {
            stats.massKg * 1.2f * sign(vForward)
        } else 0f

        // Slope gravity force from road pitch
        val nextPt = map.roadPoints[(state.roadSampleIndex + 1) % map.roadPoints.size]
        val prevPt = map.roadPoints[(state.roadSampleIndex - 1 + map.roadPoints.size) % map.roadPoints.size]
        val slopeRun = hypot(nextPt.x - prevPt.x, nextPt.y - prevPt.y).coerceAtLeast(1f)
        val roadSlope = ((nextPt.z - prevPt.z) / slopeRun).coerceIn(-0.18f, 0.18f)
        val alignWithRoad = fx * cos(sample.point.tangentAngle) + fy * sin(sample.point.tangentAngle)
        val slopeForce = -stats.massKg * 9.81f * roadSlope * alignWithRoad * 0.55f

        var netForward = driveForce - aeroDrag - rollingDrag - engineBrake + slopeForce
        if (brakeForceMag > 0f && absSpeed > 0.15f) {
            netForward -= sign(vForward) * brakeForceMag
        }

        val prevForward = vForward
        vForward += (netForward / stats.massKg) * dt
        if (brakeForceMag > 0f && sign(prevForward) != sign(vForward) && abs(prevForward) < 2.2f) {
            vForward = 0f
        }
        vForward = vForward.coerceIn(-16f, maxSpeedMs * 1.05f)

        // Pacejka-inspired lateral slip & realistic steering yaw rate
        val wheelbase = vehicleId.wheelbaseM
        val steerYawTarget = (vForward / wheelbase) * sin(state.steerAngleRad) *
            (1f / (1f + absSpeed * absSpeed * 0.0018f / stats.suspensionStiffness))
        val handbrakeDriftBoost = if (input.handbrake && absSpeed > 4f) 1.48f else 1.0f
        state.angularVel += (steerYawTarget * handbrakeDriftBoost - state.angularVel) * (7.5f * dt).coerceAtMost(1f)

        val lateralDamping = if (input.handbrake) {
            1.9f * gripBase
        } else {
            (6.2f * gripBase * stats.suspensionStiffness)
        }
        vLateral *= (1f - (lateralDamping * dt).coerceAtMost(0.92f))
        // Add cornering slip sensation
        vLateral -= state.angularVel * wheelbase * 0.14f * (if (input.handbrake) 1.55f else 1f)

        // Recompose world velocity
        state.vx = fx * vForward + rx * vLateral
        state.vy = fy * vForward + ry * vLateral
        state.heading = WorldMapBuilder.normalizeAngle(state.heading + state.angularVel * dt)

        val dx = state.vx * dt
        val dy = state.vy * dt
        state.x += dx
        state.y += dy
        state.distanceMeters += hypot(dx, dy)

        // World boundary soft guardrails
        if (state.x < map.worldMinX) { state.x = map.worldMinX; state.vx = abs(state.vx) * 0.4f; state.impactShake = 0.7f }
        if (state.x > map.worldMaxX) { state.x = map.worldMaxX; state.vx = -abs(state.vx) * 0.4f; state.impactShake = 0.7f }
        if (state.y < map.worldMinY) { state.y = map.worldMinY; state.vy = abs(state.vy) * 0.4f; state.impactShake = 0.7f }
        if (state.y > map.worldMaxY) { state.y = map.worldMaxY; state.vy = -abs(state.vy) * 0.4f; state.impactShake = 0.7f }

        // Light obstacle collision with large buildings / stone houses
        for (obj in map.scenery) {
            if (obj.kind == SceneryKind.CITY_BUILDING || obj.kind == SceneryKind.STONE_HOUSE || obj.kind == SceneryKind.PAGODA_TEMPLE) {
                val objRadius = when (obj.kind) {
                    SceneryKind.PAGODA_TEMPLE -> 12f
                    SceneryKind.CITY_BUILDING -> 7.5f * obj.scale
                    else -> 5.0f * obj.scale
                }
                val cdx = state.x - obj.x
                val cdy = state.y - obj.y
                val minD = objRadius + 2.0f
                val dSq = cdx * cdx + cdy * cdy
                if (dSq < minD * minD && dSq > 0.001f) {
                    val d = sqrt(dSq)
                    val nx = cdx / d
                    val ny = cdy / d
                    val overlap = minD - d
                    state.x += nx * overlap
                    state.y += ny * overlap
                    val impact = -(state.vx * nx + state.vy * ny)
                    if (impact > 1f) {
                        state.vx += nx * impact * 1.35f
                        state.vy += ny * impact * 1.35f
                        state.vx *= 0.65f
                        state.vy *= 0.65f
                        state.impactShake = (impact / 12f).coerceIn(0.2f, 1.0f)
                        state.damagePct = (state.damagePct + impact * 0.45f).coerceAtMost(100f)
                    }
                }
            }
        }

        // Update derived telemetry
        state.speedMs = hypot(state.vx, state.vy)
        state.speedKmh = state.speedMs * 3.6f
        state.lateralSlip = abs(vLateral)
        state.wheelSpinRad += (vForward / wheelRadiusM) * dt

        // Dynamic body roll, pitch & suspension bounce
        val latAccel = vForward * state.angularVel
        val longAccel = (vForward - prevForward) / dt
        val rollTarget = (latAccel * stats.cgHeightM * 0.018f / stats.suspensionStiffness).coerceIn(-0.18f, 0.18f)
        val pitchTarget = (-longAccel * stats.cgHeightM * 0.012f / stats.suspensionStiffness).coerceIn(-0.12f, 0.12f)
        state.bodyRollRad += (rollTarget - state.bodyRollRad) * (8f * dt).coerceAtMost(1f)
        state.bodyPitchRad += (pitchTarget - state.bodyPitchRad) * (8f * dt).coerceAtMost(1f)

        bumpTime += dt * (2f + state.speedMs * 0.85f)
        val roadBump = if (state.speedMs > 1f) {
            sin(bumpTime * 2.1f) * cos(bumpTime * 0.9f) * state.surface.bumpiness *
                (state.speedKmh / 45f).coerceIn(0.2f, 1.4f) * (1f / stats.suspensionStiffness)
        } else 0f
        val springForce = (roadBump * 0.12f - state.suspensionBounce) * 58f * stats.suspensionStiffness
        state.suspensionVel = (state.suspensionVel + springForce * dt) * (1f - 6.5f * dt).coerceAtLeast(0.1f)
        state.suspensionBounce = (state.suspensionBounce + state.suspensionVel * dt).coerceIn(-0.14f, 0.14f)
        state.impactShake = (state.impactShake - 2.6f * dt).coerceAtLeast(0f)

        // Lights & Horn state
        state.brakeLightOn = input.brake > 0.08f || input.handbrake
        state.reverseLightOn = state.gear == -1
        state.hornOn = input.hornActive
    }

    private fun updateAiVehicles(dt: Float) {
        for (ai in aiVehicles) {
            val advance = ai.targetSpeedMs * dt
            ai.roadDist = (ai.roadDist + advance) % map.totalLengthM
            val pt = map.getPointByDistance(ai.roadDist)
            val rightX = -sin(pt.tangentAngle)
            val rightY = cos(pt.tangentAngle)
            val targetX = pt.x + rightX * ai.targetLaneOffset
            val targetY = pt.y + rightY * ai.targetLaneOffset

            val desiredHeading = atan2(targetY - ai.y, targetX - ai.x)
            val diff = WorldMapBuilder.normalizeAngle(desiredHeading - ai.heading)
            ai.steerAngle = diff.coerceIn(-0.5f, 0.5f)
            ai.heading = WorldMapBuilder.normalizeAngle(ai.heading + diff * (5f * dt).coerceAtMost(1f))

            val dist = hypot(targetX - ai.x, targetY - ai.y)
            val moveSpeed = (ai.targetSpeedMs * (1f - abs(pt.curvature) * 6f).coerceIn(0.55f, 1.05f))
            ai.speedKmh = moveSpeed * 3.6f
            if (dist > 0.05f) {
                ai.x += ((targetX - ai.x) / dist) * min(dist, moveSpeed * dt)
                ai.y += ((targetY - ai.y) / dist) * min(dist, moveSpeed * dt)
            }
            ai.z = pt.z
            ai.brakeLight = abs(pt.curvature) > 0.03f
            ai.lapProgress = ai.roadDist / map.totalLengthM

            // Light bump avoidance with player
            val pdx = state.x - ai.x
            val pdy = state.y - ai.y
            val pDist = hypot(pdx, pdy)
            if (pDist in 0.01f..3.6f) {
                val push = (3.6f - pDist) * 0.5f
                val nx = pdx / pDist
                val ny = pdy / pDist
                state.x += nx * push
                state.y += ny * push
                state.vx += nx * 2.5f
                state.vy += ny * 2.5f
                state.impactShake = 0.45f
            }
        }
    }

    private fun updateParticlesAndSkids(dt: Float, input: ControlInput) {
        val fx = cos(state.heading)
        val fy = sin(state.heading)
        val rx = -fy
        val ry = fx

        val rearOffset = -vehicleId.wheelbaseM * 0.48f
        val halfTrack = vehicleId.trackWidthM * 0.48f
        val wlX = state.x + fx * rearOffset - rx * halfTrack
        val wlY = state.y + fy * rearOffset - ry * halfTrack
        val wrX = state.x + fx * rearOffset + rx * halfTrack
        val wrY = state.y + fy * rearOffset + ry * halfTrack

        val isDrifting = (state.lateralSlip > 2.2f || (input.handbrake && state.speedKmh > 14f)) && state.speedMs > 2.5f
        val isKickup = state.speedMs > 4.5f && state.surface != SurfaceType.ASPHALT

        // Skid marks
        if (hasPrevWheel && (isDrifting || state.surface == SurfaceType.MUD)) {
            val isMud = state.surface == SurfaceType.MUD || state.surface == SurfaceType.GRASS
            skidMarks.add(SkidMark(lastWheelLeftX, lastWheelLeftY, wlX, wlY, isMud, if (isMud) 0.5f else 0.42f))
            skidMarks.add(SkidMark(lastWheelRightX, lastWheelRightY, wrX, wrY, isMud, if (isMud) 0.5f else 0.42f))
            while (skidMarks.size > 180) skidMarks.removeAt(0)
        }
        lastWheelLeftX = wlX
        lastWheelLeftY = wlY
        lastWheelRightX = wrX
        lastWheelRightY = wrY
        hasPrevWheel = true

        // Emit dust, mud, water spray, tire smoke, exhaust
        particleAccum += dt
        if (particleAccum > 0.045f) {
            particleAccum = 0f
            if (isDrifting && state.surface == SurfaceType.ASPHALT) {
                emitParticle(wlX, wlY, ParticleKind.SMOKE, 0.9f)
                emitParticle(wrX, wrY, ParticleKind.SMOKE, 0.9f)
            } else if (isKickup) {
                val kind = when (state.surface) {
                    SurfaceType.WATER_SPLASH -> ParticleKind.WATER
                    SurfaceType.MUD -> ParticleKind.MUD
                    else -> ParticleKind.DUST
                }
                emitParticle(wlX, wlY, kind, 0.75f)
                emitParticle(wrX, wrY, kind, 0.75f)
            }
            if (input.throttle > 0.5f || state.engineRpm > vehicleId.redlineRpm * 0.75f) {
                val exX = state.x - fx * (vehicleId.lengthM * 0.52f) + rx * (halfTrack * 0.65f)
                val exY = state.y - fy * (vehicleId.lengthM * 0.52f) + ry * (halfTrack * 0.65f)
                emitParticle(exX, exY, ParticleKind.EXHAUST, 0.45f)
            }
        }

        // Step existing particles
        var i = particles.lastIndex
        while (i >= 0) {
            val pt = particles[i]
            pt.life += dt
            if (pt.life >= pt.maxLife) {
                particles.removeAt(i)
            } else {
                pt.x += pt.vx * dt
                pt.y += pt.vy * dt
                pt.z += pt.vz * dt
                pt.vz -= 2.2f * dt
                pt.size += dt * 1.4f
            }
            i--
        }

        // Drift score & bonus coins
        if (driftCoinCooldown > 0f) driftCoinCooldown -= dt
        if (isDrifting) {
            state.driftScoreActive += state.lateralSlip * dt * 12f
            if (state.driftScoreActive >= 25f && driftCoinCooldown <= 0f) {
                val pts = state.driftScoreActive.toInt()
                state.totalCoinsSession += 5
                hudDriftText = "DRIFT +$pts · +5c"
                state.driftBannerTimer = 1.3f
                driftCoinCooldown = 1.4f
                state.driftScoreActive = 0f
            }
        } else {
            state.driftScoreActive = (state.driftScoreActive - dt * 20f).coerceAtLeast(0f)
        }
        if (state.driftBannerTimer > 0f) {
            state.driftBannerTimer -= dt
            if (state.driftBannerTimer <= 0f) hudDriftText = null
        }

        // Cruise distance coin drip
        if (state.speedMs > 3f) {
            coinAccum += state.speedMs * dt
            if (coinAccum >= 180f) {
                coinAccum = 0f
                state.totalCoinsSession += 10
            }
        }
    }

    private fun emitParticle(x: Float, y: Float, kind: ParticleKind, size: Float) {
        if (particles.size >= 150) particles.removeAt(0)
        val jitterX = (((x * 13f + particles.size).toInt() % 11) - 5) * 0.25f
        val jitterY = (((y * 17f + particles.size).toInt() % 11) - 5) * 0.25f
        particles.add(
            WorldParticle(
                x = x,
                y = y,
                z = state.z + 0.2f,
                vx = -state.vx * 0.15f + jitterX,
                vy = -state.vy * 0.15f + jitterY,
                vz = when (kind) {
                    ParticleKind.WATER -> 3.0f
                    ParticleKind.MUD -> 2.1f
                    else -> 1.1f
                },
                size = size,
                life = 0f,
                maxLife = when (kind) {
                    ParticleKind.EXHAUST -> 0.45f
                    ParticleKind.WATER -> 0.55f
                    else -> 0.85f
                },
                kind = kind
            )
        )
    }

    private fun updateRaceLogic(dt: Float, remotePeersCount: Int) {
        val isRaceMode = mode == GameMode.CHECKPOINT_RACE || mode == GameMode.AI_RIVALS || mode == GameMode.LAN_MULTIPLAYER
        if (isRaceMode && !state.raceFinished) {
            state.raceElapsedSec += dt
            val gate = map.checkpoints.getOrNull(state.nextCheckpointIdx)
            if (gate != null) {
                val dist = hypot(state.x - gate.x, state.y - gate.y)
                if (dist <= gate.radius + 7f) {
                    state.totalCoinsSession += 25
                    state.nextCheckpointIdx = (state.nextCheckpointIdx + 1) % map.checkpoints.size
                    hudDriftText = "CHECKPOINT +25c"
                    state.driftBannerTimer = 1.2f
                    if (state.nextCheckpointIdx == 0) {
                        if (mode == GameMode.AI_RIVALS || mode == GameMode.CHECKPOINT_RACE) {
                            if (state.lapCount >= state.totalLaps) {
                                state.raceFinished = true
                                state.totalCoinsSession += 120
                            } else {
                                state.lapCount++
                            }
                        } else {
                            state.lapCount++
                        }
                    }
                }
            }
        }

        val playerProgress = (state.lapCount - 1) + (state.nextCheckpointIdx.toFloat() / map.checkpoints.size)
        var pos = 1
        for (ai in aiVehicles) {
            if (ai.lapProgress > playerProgress && mode == GameMode.AI_RIVALS) pos++
        }
        state.racePosition = pos
        state.totalRacers = (if (mode == GameMode.AI_RIVALS) aiVehicles.size + 1 else 1 + remotePeersCount)
    }

    fun snapshot(): HudSnapshot {
        val deg = (((state.heading * 180f / PI.toFloat()) % 360f) + 360f) % 360f
        val gearLabel = when (state.gear) {
            -1 -> "R"
            0 -> "N"
            else -> state.gear.toString()
        }
        return HudSnapshot(
            speedKmh = state.speedKmh.toInt(),
            rpm = state.engineRpm.toInt(),
            maxRpm = vehicleId.maxRpm.toInt(),
            redlineRpm = vehicleId.redlineRpm.toInt(),
            gearLabel = gearLabel,
            driveTrain = state.driveTrainMode,
            surface = state.surface,
            headingDeg = deg.toInt(),
            elevationM = (state.z * 8f + 1350f).toInt(), // Authentic Kathmandu/Pokhara altitude meters!
            raceTimeSec = state.raceElapsedSec,
            checkpointIndex = state.nextCheckpointIdx,
            totalCheckpoints = map.checkpoints.size,
            lap = state.lapCount,
            totalLaps = state.totalLaps,
            position = state.racePosition,
            totalRacers = state.totalRacers,
            coinsEarned = state.totalCoinsSession,
            distanceKm = state.distanceMeters / 1000f,
            driftBonusText = hudDriftText,
            onRoad = state.onRoad,
            headlightOn = state.headlightOn,
            hazardOn = state.hazardOn,
            raceFinished = state.raceFinished,
            rpmFlash = state.rpmRedlineFlash,
            slipWarning = state.lateralSlip > 2.4f,
            damagePct = state.damagePct.toInt()
        )
    }
}
