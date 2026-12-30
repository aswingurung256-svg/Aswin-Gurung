package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore by preferencesDataStore(name = "himaldrive_prefs")

class GameStorage(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val modAdapter = moshi.adapter(VehicleModConfig::class.java)

    private object Keys {
        val DRIVER_NAME = stringPreferencesKey("driver_name")
        val COINS = intPreferencesKey("coins")
        val TOTAL_KM = floatPreferencesKey("total_km")
        val SELECTED_VEHICLE = stringPreferencesKey("selected_vehicle")
        val UNLOCKED_VEHICLES = stringSetPreferencesKey("unlocked_vehicles")
        val CONTROL_SCHEME = stringPreferencesKey("control_scheme")
        val TRANSMISSION = stringPreferencesKey("transmission")
        val CAMERA_MODE = stringPreferencesKey("camera_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")

        fun modKey(vehicleId: VehicleId) = stringPreferencesKey("mod_${vehicleId.name}")
        fun bestTimeKey(mapId: MapId) = floatPreferencesKey("best_${mapId.name}")
    }

    val profileFlow: Flow<PlayerProfileState> = context.gameDataStore.data.map { prefs ->
        val selectedVehicle = VehicleId.entries.firstOrNull {
            it.name == prefs[Keys.SELECTED_VEHICLE]
        } ?: VehicleId.BOLERO_CAMPER

        val unlockedRaw = prefs[Keys.UNLOCKED_VEHICLES]
        val unlocked = if (unlockedRaw.isNullOrEmpty()) {
            setOf(VehicleId.BOLERO_CAMPER, VehicleId.SCORPIO_S11, VehicleId.OMNI_VAN)
        } else {
            unlockedRaw.mapNotNull { name -> VehicleId.entries.firstOrNull { it.name == name } }
                .toSet()
                .ifEmpty { setOf(VehicleId.BOLERO_CAMPER, VehicleId.SCORPIO_S11, VehicleId.OMNI_VAN) }
        }

        val modsMap = VehicleId.entries.associateWith { vid ->
            val raw = prefs[Keys.modKey(vid)]
            val parsed = if (raw != null) {
                runCatching { modAdapter.fromJson(raw) }.getOrNull()
            } else null
            parsed ?: VehicleSpecsCalculator.defaultModFor(vid)
        }

        val bestTimes = buildMap {
            MapId.entries.forEach { mapId ->
                prefs[Keys.bestTimeKey(mapId)]?.let { put(mapId, it) }
            }
        }

        PlayerProfileState(
            driverName = prefs[Keys.DRIVER_NAME]?.takeIf { it.isNotBlank() } ?: "SherpaDriver",
            coins = prefs[Keys.COINS] ?: 650,
            totalDistanceKm = prefs[Keys.TOTAL_KM] ?: 0f,
            selectedVehicle = selectedVehicle,
            unlockedVehicles = unlocked,
            vehicleMods = modsMap,
            bestTimesSec = bestTimes,
            controlScheme = ControlScheme.entries.firstOrNull {
                it.name == prefs[Keys.CONTROL_SCHEME]
            } ?: ControlScheme.STEERING_WHEEL,
            transmissionMode = TransmissionMode.entries.firstOrNull {
                it.name == prefs[Keys.TRANSMISSION]
            } ?: TransmissionMode.AUTO,
            preferredCamera = CameraMode.entries.firstOrNull {
                it.name == prefs[Keys.CAMERA_MODE]
            } ?: CameraMode.CHASE_3D,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun saveSelectedVehicle(vehicleId: VehicleId) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SELECTED_VEHICLE] = vehicleId.name
        }
    }

    suspend fun saveVehicleMods(vehicleId: VehicleId, mods: VehicleModConfig) {
        val json = modAdapter.toJson(mods)
        context.gameDataStore.edit { prefs ->
            prefs[Keys.modKey(vehicleId)] = json
        }
    }

    suspend fun unlockVehicle(vehicleId: VehicleId, remainingCoins: Int) {
        context.gameDataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_VEHICLES]
                ?: setOf(VehicleId.BOLERO_CAMPER.name, VehicleId.SCORPIO_S11.name, VehicleId.OMNI_VAN.name)
            prefs[Keys.UNLOCKED_VEHICLES] = current + vehicleId.name
            prefs[Keys.COINS] = remainingCoins.coerceAtLeast(0)
            prefs[Keys.SELECTED_VEHICLE] = vehicleId.name
        }
    }

    suspend fun addDriveRewards(coinsEarned: Int, distanceKm: Float, mapId: MapId? = null, lapTimeSec: Float? = null) {
        context.gameDataStore.edit { prefs ->
            val curCoins = prefs[Keys.COINS] ?: 650
            prefs[Keys.COINS] = (curCoins + coinsEarned).coerceAtLeast(0)
            val curKm = prefs[Keys.TOTAL_KM] ?: 0f
            prefs[Keys.TOTAL_KM] = curKm + distanceKm.coerceAtLeast(0f)
            if (mapId != null && lapTimeSec != null && lapTimeSec > 5f) {
                val existing = prefs[Keys.bestTimeKey(mapId)]
                if (existing == null || lapTimeSec < existing) {
                    prefs[Keys.bestTimeKey(mapId)] = lapTimeSec
                }
            }
        }
    }

    suspend fun updateSettings(
        driverName: String? = null,
        controlScheme: ControlScheme? = null,
        transmissionMode: TransmissionMode? = null,
        preferredCamera: CameraMode? = null,
        soundEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null
    ) {
        context.gameDataStore.edit { prefs ->
            driverName?.let { prefs[Keys.DRIVER_NAME] = it.trim().take(18).ifBlank { "Driver" } }
            controlScheme?.let { prefs[Keys.CONTROL_SCHEME] = it.name }
            transmissionMode?.let { prefs[Keys.TRANSMISSION] = it.name }
            preferredCamera?.let { prefs[Keys.CAMERA_MODE] = it.name }
            soundEnabled?.let { prefs[Keys.SOUND_ENABLED] = it }
            hapticsEnabled?.let { prefs[Keys.HAPTICS_ENABLED] = it }
        }
    }

    suspend fun resetAll() {
        context.gameDataStore.edit { it.clear() }
    }
}
