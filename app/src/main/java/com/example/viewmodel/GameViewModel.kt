package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveSessionConfig
import com.example.data.CameraMode
import com.example.data.ControlScheme
import com.example.data.GameMode
import com.example.data.GameStorage
import com.example.data.MapId
import com.example.data.PlayerProfileState
import com.example.data.ScreenRoute
import com.example.data.TimeOfDay
import com.example.data.TransmissionMode
import com.example.data.VehicleId
import com.example.data.VehicleModConfig
import com.example.network.LanMultiplayerEngine
import com.example.network.MultiplayerSessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val storage = GameStorage(application.applicationContext)
    val multiplayerEngine = LanMultiplayerEngine()

    val profile: StateFlow<PlayerProfileState> = storage.profileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PlayerProfileState()
    )

    val multiplayerState: StateFlow<MultiplayerSessionState> = multiplayerEngine.state

    private val _currentRoute = MutableStateFlow(ScreenRoute.HOME)
    val currentRoute: StateFlow<ScreenRoute> = _currentRoute.asStateFlow()

    private val _sessionConfig = MutableStateFlow(ActiveSessionConfig())
    val sessionConfig: StateFlow<ActiveSessionConfig> = _sessionConfig.asStateFlow()

    private val _selectedTimeOfDay = MutableStateFlow(TimeOfDay.GOLDEN_HOUR)
    val selectedTimeOfDay: StateFlow<TimeOfDay> = _selectedTimeOfDay.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun navigate(route: ScreenRoute) {
        _currentRoute.value = route
        if (route == ScreenRoute.MULTIPLAYER) {
            multiplayerEngine.refreshLocalIp()
        }
    }

    fun navigateBack() {
        _currentRoute.value = ScreenRoute.HOME
    }

    fun setTimeOfDay(timeOfDay: TimeOfDay) {
        _selectedTimeOfDay.value = timeOfDay
    }

    fun launchDrive(
        mapId: MapId,
        mode: GameMode,
        timeOfDay: TimeOfDay = mapId.defaultTimeOfDay,
        roomCode: String = "",
        isHost: Boolean = false
    ) {
        _sessionConfig.value = ActiveSessionConfig(
            mapId = mapId,
            gameMode = mode,
            timeOfDay = timeOfDay,
            roomCode = roomCode,
            isHost = isHost
        )
        _currentRoute.value = ScreenRoute.DRIVE
    }

    fun selectVehicle(vehicleId: VehicleId) {
        val current = profile.value
        if (vehicleId in current.unlockedVehicles) {
            viewModelScope.launch { storage.saveSelectedVehicle(vehicleId) }
        }
    }

    fun unlockVehicle(vehicleId: VehicleId) {
        val current = profile.value
        if (vehicleId in current.unlockedVehicles) return
        if (current.coins >= vehicleId.unlockCost) {
            viewModelScope.launch {
                storage.unlockVehicle(vehicleId, current.coins - vehicleId.unlockCost)
                showBanner("${vehicleId.displayName} unlocked!")
            }
        } else {
            showBanner("Need ${vehicleId.unlockCost - current.coins} more coins to unlock.")
        }
    }

    fun saveMods(vehicleId: VehicleId, mods: VehicleModConfig) {
        viewModelScope.launch {
            storage.saveVehicleMods(vehicleId, mods)
            showBanner("Modifications saved to garage")
        }
    }

    fun recordSessionRewards(coinsEarned: Int, distanceKm: Float, mapId: MapId?, lapTimeSec: Float?) {
        if (coinsEarned <= 0 && distanceKm <= 0.01f) return
        viewModelScope.launch {
            storage.addDriveRewards(coinsEarned, distanceKm, mapId, lapTimeSec)
        }
    }

    fun updateSettings(
        driverName: String? = null,
        controlScheme: ControlScheme? = null,
        transmissionMode: TransmissionMode? = null,
        preferredCamera: CameraMode? = null,
        soundEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            storage.updateSettings(
                driverName = driverName,
                controlScheme = controlScheme,
                transmissionMode = transmissionMode,
                preferredCamera = preferredCamera,
                soundEnabled = soundEnabled,
                hapticsEnabled = hapticsEnabled
            )
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            storage.resetAll()
            showBanner("Garage and records reset")
        }
    }

    fun startLanDiscovery() {
        multiplayerEngine.startDiscovery()
    }

    fun hostLanLobby(mapId: MapId) {
        val code = multiplayerEngine.hostLobby(profile.value.driverName, mapId)
        if (code.isNotBlank()) {
            launchDrive(mapId = mapId, mode = GameMode.LAN_MULTIPLAYER, roomCode = code, isHost = true)
        }
    }

    fun joinLanLobby(hostIp: String, roomCode: String, mapId: MapId) {
        if (multiplayerEngine.joinLobby(hostIp, roomCode)) {
            launchDrive(mapId = mapId, mode = GameMode.LAN_MULTIPLAYER, roomCode = roomCode, isHost = false)
        }
    }

    fun leaveLanSession() {
        multiplayerEngine.leaveSession()
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    override fun onCleared() {
        super.onCleared()
        multiplayerEngine.leaveSession()
    }
}
