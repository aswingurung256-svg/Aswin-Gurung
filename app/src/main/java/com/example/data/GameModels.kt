package com.example.data

import androidx.compose.ui.graphics.Color
import com.squareup.moshi.JsonClass

enum class VehicleId(
    val displayName: String,
    val subtitle: String,
    val badge: String,
    val baseMassKg: Float,
    val wheelbaseM: Float,
    val trackWidthM: Float,
    val lengthM: Float,
    val widthM: Float,
    val heightM: Float,
    val cgHeightM: Float,
    val basePowerHp: Float,
    val baseTorqueNm: Float,
    val maxRpm: Float,
    val redlineRpm: Float,
    val baseTopSpeedKmh: Float,
    val baseGripAsphalt: Float,
    val baseGripOffRoad: Float,
    val baseSuspensionStiffness: Float,
    val supportsFourWd: Boolean,
    val isFrontWheelDrive: Boolean,
    val defaultPaintId: String,
    val defaultPlate: String,
    val unlockCost: Int,
    val gearRatios: List<Float>,
    val finalDrive: Float
) {
    BOLERO_CAMPER(
        displayName = "Bolero Double Camper",
        subtitle = "Mahindra 4x4 Pickup",
        badge = "4WD PICKUP",
        baseMassKg = 1920f,
        wheelbaseM = 3.01f,
        trackWidthM = 1.62f,
        lengthM = 4.98f,
        widthM = 1.82f,
        heightM = 1.86f,
        cgHeightM = 0.78f,
        basePowerHp = 118f,
        baseTorqueNm = 260f,
        maxRpm = 4600f,
        redlineRpm = 4200f,
        baseTopSpeedKmh = 135f,
        baseGripAsphalt = 0.92f,
        baseGripOffRoad = 0.88f,
        baseSuspensionStiffness = 1.0f,
        supportsFourWd = true,
        isFrontWheelDrive = false,
        defaultPaintId = "white",
        defaultPlate = "BA 2 CHA 4488",
        unlockCost = 0,
        gearRatios = listOf(-3.8f, 0f, 3.95f, 2.28f, 1.46f, 1.0f, 0.79f),
        finalDrive = 4.30f
    ),
    SCORPIO_S11(
        displayName = "Scorpio S11",
        subtitle = "Mahindra Trail SUV",
        badge = "4WD SUV",
        baseMassKg = 1850f,
        wheelbaseM = 2.68f,
        trackWidthM = 1.66f,
        lengthM = 4.46f,
        widthM = 1.88f,
        heightM = 1.93f,
        cgHeightM = 0.82f,
        basePowerHp = 148f,
        baseTorqueNm = 320f,
        maxRpm = 4800f,
        redlineRpm = 4400f,
        baseTopSpeedKmh = 165f,
        baseGripAsphalt = 0.98f,
        baseGripOffRoad = 0.86f,
        baseSuspensionStiffness = 1.15f,
        supportsFourWd = true,
        isFrontWheelDrive = false,
        defaultPaintId = "obsidian",
        defaultPlate = "GA 1 JA 7721",
        unlockCost = 0,
        gearRatios = listOf(-3.5f, 0f, 3.78f, 2.15f, 1.38f, 1.0f, 0.76f),
        finalDrive = 4.10f
    ),
    OMNI_VAN(
        displayName = "Omni Van",
        subtitle = "Maruti City Micro-Van",
        badge = "RWD VAN",
        baseMassKg = 920f,
        wheelbaseM = 1.84f,
        trackWidthM = 1.34f,
        lengthM = 3.37f,
        widthM = 1.48f,
        heightM = 1.72f,
        cgHeightM = 0.74f,
        basePowerHp = 68f,
        baseTorqueNm = 128f,
        maxRpm = 5800f,
        redlineRpm = 5300f,
        baseTopSpeedKmh = 118f,
        baseGripAsphalt = 0.86f,
        baseGripOffRoad = 0.62f,
        baseSuspensionStiffness = 0.82f,
        supportsFourWd = false,
        isFrontWheelDrive = false,
        defaultPaintId = "taxi_gold",
        defaultPlate = "BA 1 JA 2094",
        unlockCost = 0,
        gearRatios = listOf(-3.4f, 0f, 3.65f, 2.02f, 1.35f, 1.0f, 0.83f),
        finalDrive = 4.45f
    ),
    SUMO_GOLD(
        displayName = "Sumo Gold",
        subtitle = "Tata Mountain Cruiser",
        badge = "4WD MUV",
        baseMassKg = 1980f,
        wheelbaseM = 2.43f,
        trackWidthM = 1.60f,
        lengthM = 4.26f,
        widthM = 1.76f,
        heightM = 1.98f,
        cgHeightM = 0.85f,
        basePowerHp = 126f,
        baseTorqueNm = 285f,
        maxRpm = 4500f,
        redlineRpm = 4100f,
        baseTopSpeedKmh = 142f,
        baseGripAsphalt = 0.89f,
        baseGripOffRoad = 0.90f,
        baseSuspensionStiffness = 1.05f,
        supportsFourWd = true,
        isFrontWheelDrive = false,
        defaultPaintId = "crimson",
        defaultPlate = "NA 1 JA 5530",
        unlockCost = 400,
        gearRatios = listOf(-3.7f, 0f, 3.88f, 2.24f, 1.44f, 1.0f, 0.80f),
        finalDrive = 4.22f
    )
}

enum class VehiclePaint(val id: String, val label: String, val hex: Long) {
    WHITE("white", "Himal White", 0xFFF1F5F9),
    TAXI_GOLD("taxi_gold", "Taxi Gold", 0xFFF59E0B),
    CRIMSON("crimson", "Rhododendron", 0xFFDC2626),
    EVEREST_BLUE("everest_blue", "Everest Blue", 0xFF2563EB),
    MUSTANG_OLIVE("mustang_olive", "Mustang Olive", 0xFF4D6B4A),
    OBSIDIAN("obsidian", "Obsidian", 0xFF1F2937),
    SUNSET_ORANGE("sunset_orange", "Sunset", 0xFFEA580C),
    SILVER_MIST("silver_mist", "Silver Mist", 0xFF94A3B8),
    TEAL_STORM("teal_storm", "Alpine Teal", 0xFF0D9488),
    BURGUNDY("burgundy", "Burgundy", 0xFF881337);

    val color: Color get() = Color(hex)

    companion object {
        fun fromId(id: String): VehiclePaint = entries.firstOrNull { it.id == id } ?: WHITE
    }
}

enum class LiveryStyle(val label: String) {
    CLEAN("Clean"),
    TAXI_STRIPE("Nepali Taxi"),
    OVERLAND("4x4 Overland"),
    RALLY("Mountain Rally")
}

enum class LiftKit(val label: String, val extraHeightM: Float, val offRoadBonus: Float, val cgPenalty: Float) {
    STOCK("Stock", 0f, 0f, 0f),
    TRAIL_2("+2\" Trail", 0.08f, 0.09f, 0.04f),
    EXTREME_4("+4\" Extreme", 0.16f, 0.17f, 0.09f)
}

enum class TireType(
    val label: String,
    val asphaltGripMod: Float,
    val offRoadGripMod: Float,
    val rollingDragMod: Float,
    val visualThickness: Float
) {
    STREET("Highway HT", 1.08f, 0.80f, 0.94f, 1.0f),
    ALL_TERRAIN("All-Terrain AT", 1.00f, 1.05f, 1.00f, 1.15f),
    MUD_TERRAIN("Mud-Terrain MT", 0.90f, 1.24f, 1.08f, 1.30f)
}

enum class BumperType(val label: String, val massAddKg: Float) {
    STOCK("Stock", 0f),
    CHROME_BULLBAR("Bullbar", 38f),
    WINCH_HEAVY("Winch Steel", 64f)
}

enum class RoofSetup(val label: String, val massAddKg: Float) {
    NONE("Clean", 0f),
    LUGGAGE_CARRIER("Carrier", 22f),
    OVERLAND_RACK("Rack + Cans", 46f),
    CARGO_TARP("Camper Tarp", 58f)
}

enum class ExhaustStage(val label: String, val powerMult: Float, val torqueMult: Float) {
    STOCK("Stock", 1.00f, 1.00f),
    SPORT("Sport Pipe", 1.14f, 1.12f),
    STAGE_2_TURBO("Stage 2 Turbo", 1.32f, 1.28f)
}

@JsonClass(generateAdapter = true)
data class VehicleModConfig(
    val paintId: String = "white",
    val livery: LiveryStyle = LiveryStyle.CLEAN,
    val liftKit: LiftKit = LiftKit.STOCK,
    val tireType: TireType = TireType.ALL_TERRAIN,
    val bumperType: BumperType = BumperType.STOCK,
    val roofSetup: RoofSetup = RoofSetup.NONE,
    val snorkel: Boolean = false,
    val ledLightBar: Boolean = false,
    val exhaustStage: ExhaustStage = ExhaustStage.STOCK,
    val plateNumber: String = "BA 2 CHA 4488",
    val steeringSensitivity: Float = 1.0f, // 0.6..1.5
    val suspensionStiffness: Float = 1.0f, // 0.7..1.4
    val brakeBias: Float = 0.62f, // 0.45..0.78 front bias
    val tirePressurePsi: Float = 32f // 18..42 PSI
) {
    val paint: VehiclePaint get() = VehiclePaint.fromId(paintId)
}

data class ComputedVehicleStats(
    val powerHp: Float,
    val torqueNm: Float,
    val massKg: Float,
    val topSpeedKmh: Float,
    val asphaltGrip: Float,
    val offRoadGrip: Float,
    val waterResistance: Float,
    val cgHeightM: Float,
    val suspensionStiffness: Float,
    val powerRating: Float, // 0..1
    val speedRating: Float, // 0..1
    val gripRating: Float,  // 0..1
    val offRoadRating: Float, // 0..1
    val handlingRating: Float // 0..1
)

object VehicleSpecsCalculator {
    fun compute(vehicle: VehicleId, mods: VehicleModConfig): ComputedVehicleStats {
        val power = vehicle.basePowerHp * mods.exhaustStage.powerMult
        val torque = vehicle.baseTorqueNm * mods.exhaustStage.torqueMult
        val mass = vehicle.baseMassKg + mods.bumperType.massAddKg + mods.roofSetup.massAddKg +
            if (mods.snorkel) 6f else 0f

        // Lower PSI boosts off-road mud grip slightly, higher PSI improves asphalt roll speed
        val psiNorm = ((mods.tirePressurePsi - 18f) / 24f).coerceIn(0f, 1f)
        val psiOffRoadBonus = (1f - psiNorm) * 0.14f
        val psiAsphaltBonus = (psiNorm - 0.5f) * 0.08f

        val asphaltGrip = (vehicle.baseGripAsphalt * mods.tireType.asphaltGripMod + psiAsphaltBonus)
            .coerceIn(0.6f, 1.35f)
        val offRoadGrip = (vehicle.baseGripOffRoad * mods.tireType.offRoadGripMod +
            mods.liftKit.offRoadBonus + psiOffRoadBonus)
            .coerceIn(0.5f, 1.45f)

        val topSpeed = vehicle.baseTopSpeedKmh *
            (1f + (mods.exhaustStage.powerMult - 1f) * 0.45f) *
            (1f / mods.tireType.rollingDragMod.coerceAtLeast(0.9f)).coerceAtMost(1.06f)

        val waterRes = if (mods.snorkel) 0.92f else if (mods.liftKit == LiftKit.EXTREME_4) 0.7f else 0.42f
        val cg = vehicle.cgHeightM + mods.liftKit.cgPenalty + (if (mods.roofSetup != RoofSetup.NONE) 0.04f else 0f)
        val stiff = vehicle.baseSuspensionStiffness * mods.suspensionStiffness

        return ComputedVehicleStats(
            powerHp = power,
            torqueNm = torque,
            massKg = mass,
            topSpeedKmh = topSpeed,
            asphaltGrip = asphaltGrip,
            offRoadGrip = offRoadGrip,
            waterResistance = waterRes,
            cgHeightM = cg,
            suspensionStiffness = stiff,
            powerRating = ((power - 55f) / 150f).coerceIn(0.18f, 1f),
            speedRating = ((topSpeed - 95f) / 100f).coerceIn(0.2f, 1f),
            gripRating = ((asphaltGrip - 0.65f) / 0.6f).coerceIn(0.2f, 1f),
            offRoadRating = ((offRoadGrip - 0.45f) / 0.85f).coerceIn(0.15f, 1f),
            handlingRating = (1.1f - (cg - 0.70f) * 1.4f + (stiff - 0.9f) * 0.2f).coerceIn(0.25f, 1f)
        )
    }

    fun defaultModFor(vehicle: VehicleId): VehicleModConfig = VehicleModConfig(
        paintId = vehicle.defaultPaintId,
        livery = when (vehicle) {
            VehicleId.OMNI_VAN -> LiveryStyle.TAXI_STRIPE
            VehicleId.BOLERO_CAMPER -> LiveryStyle.OVERLAND
            VehicleId.SCORPIO_S11 -> LiveryStyle.CLEAN
            VehicleId.SUMO_GOLD -> LiveryStyle.RALLY
        },
        liftKit = when (vehicle) {
            VehicleId.BOLERO_CAMPER -> LiftKit.TRAIL_2
            else -> LiftKit.STOCK
        },
        tireType = when (vehicle) {
            VehicleId.OMNI_VAN -> TireType.STREET
            VehicleId.BOLERO_CAMPER -> TireType.MUD_TERRAIN
            else -> TireType.ALL_TERRAIN
        },
        bumperType = when (vehicle) {
            VehicleId.BOLERO_CAMPER -> BumperType.CHROME_BULLBAR
            VehicleId.SCORPIO_S11 -> BumperType.CHROME_BULLBAR
            else -> BumperType.STOCK
        },
        roofSetup = when (vehicle) {
            VehicleId.BOLERO_CAMPER -> RoofSetup.CARGO_TARP
            VehicleId.SUMO_GOLD -> RoofSetup.LUGGAGE_CARRIER
            else -> RoofSetup.NONE
        },
        snorkel = vehicle == VehicleId.BOLERO_CAMPER,
        ledLightBar = vehicle == VehicleId.BOLERO_CAMPER || vehicle == VehicleId.SCORPIO_S11,
        plateNumber = vehicle.defaultPlate
    )
}

enum class MapId(
    val displayName: String,
    val subtitle: String,
    val surfaceSummary: String,
    val defaultTimeOfDay: TimeOfDay,
    val lengthLabel: String,
    val difficultyLabel: String
) {
    CITY_ROADS(
        displayName = "Kathmandu Ring",
        subtitle = "City Roads & Boulevards",
        surfaceSummary = "Asphalt · Roundabout · Plaza",
        defaultTimeOfDay = TimeOfDay.TWILIGHT_NIGHT,
        lengthLabel = "3.4 km Loop",
        difficultyLabel = "Balanced"
    ),
    NEPALI_VILLAGE(
        displayName = "Annapurna Trail",
        subtitle = "Nepali Village Off-Road",
        surfaceSummary = "Mud · Gravel · River Bridge",
        defaultTimeOfDay = TimeOfDay.GOLDEN_HOUR,
        lengthLabel = "3.8 km Climb",
        difficultyLabel = "Technical 4x4"
    ),
    OPEN_VALLEY_COMBINED(
        displayName = "Himal Open Valley",
        subtitle = "City + Village Free Roam",
        surfaceSummary = "All Terrains · Seamless",
        defaultTimeOfDay = TimeOfDay.DAYLIGHT,
        lengthLabel = "2.6×2.6 km",
        difficultyLabel = "Open World"
    )
}

enum class GameMode(val label: String, val subtitle: String) {
    FREE_CRUISE("Free Cruise", "Open roam with traffic & sights"),
    CHECKPOINT_RACE("Time Trial", "Beat checkpoints for bonus coins"),
    AI_RIVALS("AI Convoy Race", "Race 4 local rigs through the pass"),
    LAN_MULTIPLAYER("LAN Multiplayer", "Android & iOS Wi-Fi lobby")
}

enum class ControlScheme(val label: String) {
    STEERING_WHEEL("Steering Wheel"),
    ARROWS("Arrow Buttons"),
    TILT("Tilt Sensor")
}

enum class CameraMode(val label: String) {
    CHASE_3D("Chase 3D"),
    OPEN_WORLD_2D("Open World"),
    HOOD_COCKPIT("Hood Cam")
}

enum class TransmissionMode(val label: String) {
    AUTO("Automatic"),
    MANUAL("Manual")
}

enum class DriveTrainMode(val label: String, val offRoadMult: Float, val torqueMult: Float, val maxSpeedMult: Float) {
    TWO_HI("2H", 1.0f, 1.0f, 1.0f),
    FOUR_HI("4H", 1.24f, 1.08f, 0.94f),
    FOUR_LO("4L", 1.52f, 1.65f, 0.52f)
}

enum class SurfaceType(
    val label: String,
    val gripMultiplier: Float,
    val dragFactor: Float,
    val bumpiness: Float
) {
    ASPHALT("Asphalt", 1.00f, 1.00f, 0.04f),
    GRAVEL("Gravel", 0.78f, 1.18f, 0.42f),
    MUD("Mud Rut", 0.54f, 1.68f, 0.65f),
    GRASS("Hillside", 0.68f, 1.38f, 0.50f),
    BRIDGE_PLANKS("Bridge", 0.84f, 1.08f, 0.55f),
    WATER_SPLASH("Stream", 0.58f, 1.95f, 0.30f)
}

enum class TimeOfDay(val label: String) {
    GOLDEN_HOUR("Golden Hour"),
    DAYLIGHT("Daylight"),
    TWILIGHT_NIGHT("Twilight")
}

enum class ScreenRoute {
    HOME,
    GARAGE,
    MULTIPLAYER,
    SETTINGS,
    DRIVE
}

data class ActiveSessionConfig(
    val mapId: MapId = MapId.NEPALI_VILLAGE,
    val gameMode: GameMode = GameMode.FREE_CRUISE,
    val timeOfDay: TimeOfDay = TimeOfDay.GOLDEN_HOUR,
    val roomCode: String = "",
    val isHost: Boolean = false
)

data class PlayerProfileState(
    val driverName: String = "SherpaDriver",
    val coins: Int = 650,
    val totalDistanceKm: Float = 0f,
    val selectedVehicle: VehicleId = VehicleId.BOLERO_CAMPER,
    val unlockedVehicles: Set<VehicleId> = setOf(
        VehicleId.BOLERO_CAMPER,
        VehicleId.SCORPIO_S11,
        VehicleId.OMNI_VAN
    ),
    val vehicleMods: Map<VehicleId, VehicleModConfig> = VehicleId.entries.associateWith {
        VehicleSpecsCalculator.defaultModFor(it)
    },
    val bestTimesSec: Map<MapId, Float> = emptyMap(),
    val controlScheme: ControlScheme = ControlScheme.STEERING_WHEEL,
    val transmissionMode: TransmissionMode = TransmissionMode.AUTO,
    val preferredCamera: CameraMode = CameraMode.CHASE_3D,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    val activeMods: VehicleModConfig
        get() = vehicleMods[selectedVehicle] ?: VehicleSpecsCalculator.defaultModFor(selectedVehicle)
}
