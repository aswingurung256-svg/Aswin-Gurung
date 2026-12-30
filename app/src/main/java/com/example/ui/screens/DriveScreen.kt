package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface as AndroidSurface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSessionConfig
import com.example.data.CameraMode
import com.example.data.ControlScheme
import com.example.data.ExhaustStage
import com.example.data.GameMode
import com.example.data.PlayerProfileState
import com.example.data.TransmissionMode
import com.example.engine.ControlInput
import com.example.engine.HudSnapshot
import com.example.engine.PhysicsEngine
import com.example.engine.SoundEngine
import com.example.engine.WorldMapBuilder
import com.example.network.LanMultiplayerEngine
import com.example.network.MultiplayerSessionState
import com.example.ui.components.ArrowSteeringControls
import com.example.ui.components.GaugeClusterHud
import com.example.ui.components.PedalControlCluster
import com.example.ui.components.SteeringWheelControl
import com.example.ui.render.Chase3DRenderer
import com.example.ui.render.OpenWorld2DRenderer
import com.example.ui.theme.AlpineTeal
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RhododendronCrimson
import com.example.ui.theme.SlateCockpit

@Composable
fun DriveScreen(
    profile: PlayerProfileState,
    session: ActiveSessionConfig,
    mpState: MultiplayerSessionState,
    multiplayerEngine: LanMultiplayerEngine,
    onExit: (coinsEarned: Int, distanceKm: Float, lapTimeSec: Float?) -> Unit,
    onOpenGarage: (coinsEarned: Int, distanceKm: Float) -> Unit
) {
    val context = LocalContext.current
    val mapData = remember(session.mapId) { WorldMapBuilder.getMap(session.mapId) }
    var restartSeed by remember { mutableIntStateOf(0) }

    val engine = remember(session, profile.selectedVehicle, profile.activeMods, profile.transmissionMode, restartSeed) {
        PhysicsEngine(
            map = mapData,
            vehicleId = profile.selectedVehicle,
            mods = profile.activeMods,
            mode = session.gameMode,
            transmissionMode = profile.transmissionMode
        )
    }

    val soundEngine = remember { SoundEngine() }
    var muted by remember { mutableStateOf(!profile.soundEnabled) }
    var cameraMode by remember { mutableStateOf(profile.preferredCamera) }
    var paused by remember { mutableStateOf(false) }

    // Live control inputs (updated via pointerInput / sensor without triggering full recompositions)
    var steerInput by remember { mutableFloatStateOf(0f) }
    var throttleInput by remember { mutableFloatStateOf(0f) }
    var brakeInput by remember { mutableFloatStateOf(0f) }
    var handbrakeInput by remember { mutableStateOf(false) }
    var hornInput by remember { mutableStateOf(false) }

    var frameTick by remember { mutableIntStateOf(0) }
    var animTimeSec by remember { mutableFloatStateOf(0f) }
    var hudSnapshot by remember { mutableStateOf(engine.snapshot()) }

    BackHandler { paused = !paused }

    // Start & clean up procedural audio synthesizer
    DisposableEffect(Unit) {
        soundEngine.setMuted(muted)
        soundEngine.start()
        onDispose { soundEngine.stop() }
    }
    LaunchedEffect(muted) { soundEngine.setMuted(muted) }

    // Tilt accelerometer steering remapped via DisplayManager
    DisposableEffect(profile.controlScheme) {
        if (profile.controlScheme != ControlScheme.TILT) {
            onDispose { }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val dm = context.getSystemService(DisplayManager::class.java)
            val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    val v = event?.values ?: return
                    val rotation = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: AndroidSurface.ROTATION_0
                    val lateral = when (rotation) {
                        AndroidSurface.ROTATION_90 -> v[1]
                        AndroidSurface.ROTATION_270 -> -v[1]
                        AndroidSurface.ROTATION_180 -> v[0]
                        else -> -v[0]
                    }
                    steerInput = (lateral / 5.5f).coerceIn(-1f, 1f)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) {
                sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose { sm.unregisterListener(listener) }
        }
    }

    // Main 60 FPS Game Loop
    LaunchedEffect(engine, paused) {
        var lastNanos = 0L
        var hudAccum = 0f
        var netAccum = 0f
        while (!paused) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                animTimeSec += dt

                engine.step(
                    dtRaw = dt,
                    input = ControlInput(
                        steerInput = steerInput,
                        throttle = throttleInput,
                        brake = brakeInput,
                        handbrake = handbrakeInput,
                        hornActive = hornInput
                    ),
                    remotePeersCount = mpState.peers.size
                )

                // Feed real-time sound synthesizer
                soundEngine.updateState(
                    rpm = engine.state.engineRpm,
                    maxRpm = engine.vehicleId.maxRpm,
                    throttle = throttleInput,
                    slip = (engine.state.lateralSlip / 7f).coerceIn(0f, 1f),
                    hornActive = hornInput,
                    hasTurbo = engine.mods.exhaustStage == ExhaustStage.STAGE_2_TURBO
                )

                // Stream cross-platform LAN UDP telemetry at ~15 Hz
                if (session.gameMode == GameMode.LAN_MULTIPLAYER && mpState.active) {
                    netAccum += dt
                    if (netAccum >= 0.066f) {
                        netAccum = 0f
                        multiplayerEngine.sendLocalState(
                            name = profile.driverName,
                            vehicleId = engine.vehicleId,
                            mods = engine.mods,
                            x = engine.state.x,
                            y = engine.state.y,
                            z = engine.state.z,
                            heading = engine.state.heading,
                            speedKmh = engine.state.speedKmh,
                            steerAngle = engine.state.steerAngleRad,
                            brakeLight = engine.state.brakeLightOn,
                            hornActive = engine.state.hornOn
                        )
                    }
                }

                frameTick++
                hudAccum += dt
                if (hudAccum >= 0.05f) {
                    hudAccum = 0f
                    hudSnapshot = engine.snapshot()
                }
            }
        }
    }

    val remotePeers = mpState.peers

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // FULL-BLEED 60 FPS WORLD CANVAS (Chase 3D / Open World 2D / Hood Cockpit)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("drive_canvas")
        ) {
            // Read frameTick so Compose invalidates draw pass cleanly every frame
            val tick = frameTick
            if (tick >= 0) {
                when (cameraMode) {
                    CameraMode.CHASE_3D -> Chase3DRenderer.render(
                        scope = this,
                        engine = engine,
                        remotePeers = remotePeers,
                        timeOfDay = session.timeOfDay,
                        hoodMode = false,
                        animTimeSec = animTimeSec
                    )
                    CameraMode.HOOD_COCKPIT -> Chase3DRenderer.render(
                        scope = this,
                        engine = engine,
                        remotePeers = remotePeers,
                        timeOfDay = session.timeOfDay,
                        hoodMode = true,
                        animTimeSec = animTimeSec
                    )
                    CameraMode.OPEN_WORLD_2D -> OpenWorld2DRenderer.render(
                        scope = this,
                        engine = engine,
                        remotePeers = remotePeers,
                        timeOfDay = session.timeOfDay,
                        animTimeSec = animTimeSec
                    )
                }
            }
        }

        // TOP HUD BAR & MINI-MAP
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left: Pause + Reset + Race Pill
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudIconCircle(Icons.Default.Pause, "Pause", "pause_button") { paused = true }
                        HudIconCircle(Icons.Default.Refresh, "Reset to Road", "reset_car_button") { engine.resetPlayerToRoad() }
                        HudIconCircle(Icons.Default.Videocam, "Camera Mode", "camera_toggle_button") {
                            cameraMode = when (cameraMode) {
                                CameraMode.CHASE_3D -> CameraMode.OPEN_WORLD_2D
                                CameraMode.OPEN_WORLD_2D -> CameraMode.HOOD_COCKPIT
                                CameraMode.HOOD_COCKPIT -> CameraMode.CHASE_3D
                            }
                        }
                    }

                    // Active session / Race info pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianVoid.copy(alpha = 0.72f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        val txt = when (session.gameMode) {
                            GameMode.LAN_MULTIPLAYER ->
                                "LAN ${session.roomCode} · ${remotePeers.size + 1} ONLINE"
                            GameMode.AI_RIVALS ->
                                "POS ${hudSnapshot.position}/${hudSnapshot.totalRacers} · LAP ${hudSnapshot.lap}/${hudSnapshot.totalLaps} · ${formatDriveTime(hudSnapshot.raceTimeSec)}"
                            GameMode.CHECKPOINT_RACE ->
                                "CP ${hudSnapshot.checkpointIndex}/${hudSnapshot.totalCheckpoints} · LAP ${hudSnapshot.lap}/${hudSnapshot.totalLaps} · ${formatDriveTime(hudSnapshot.raceTimeSec)}"
                            GameMode.FREE_CRUISE ->
                                "${session.mapId.displayName.uppercase()} · +${hudSnapshot.coinsEarned}c"
                        }
                        Text(
                            text = txt,
                            color = if (session.gameMode == GameMode.LAN_MULTIPLAYER) AlpineTeal else MarigoldAmber,
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Right: Tactical Mini-Map + Headlights/Hazard/Mute
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudIconCircle(
                            icon = Icons.Default.Highlight,
                            desc = "Toggle Headlights",
                            tag = "headlights_button",
                            tint = if (hudSnapshot.headlightOn) MarigoldAmber else MistGray
                        ) { engine.toggleHeadlights() }
                        HudIconCircle(
                            icon = Icons.Default.Warning,
                            desc = "Hazard Lights",
                            tag = "hazard_button",
                            tint = if (hudSnapshot.hazardOn) MarigoldAmber else MistGray
                        ) { engine.toggleHazard() }
                        HudIconCircle(
                            icon = if (muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            desc = "Mute Audio",
                            tag = "mute_button",
                            tint = if (muted) RhododendronCrimson else ChalkWhite
                        ) { muted = !muted }
                    }
                    // Corner Mini-Map
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val t = frameTick
                            if (t >= 0) OpenWorld2DRenderer.renderMiniMap(this, engine, remotePeers)
                        }
                        Text(
                            text = cameraMode.label.uppercase(),
                            color = ChalkWhite.copy(alpha = 0.85f),
                            fontFamily = JetBrainsMono,
                            fontSize = 7.sp,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                        )
                    }
                }
            }

            // Drift / Checkpoint bonus floating toast
            AnimatedVisibility(visible = hudSnapshot.driftBonusText != null) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MarigoldAmber)
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = hudSnapshot.driftBonusText.orEmpty(),
                            color = ObsidianVoid,
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }

        // BOTTOM COCKPIT CONTROLS (Steering Wheel + Gauge Cluster + Pedals + Horn)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Centered Gauge Cluster & Horn button just above main thumb zone
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Horn Hold Button
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (hornInput) MarigoldAmber else ObsidianVoid.copy(alpha = 0.78f))
                        .border(1.5.dp, MarigoldAmber.copy(alpha = 0.7f), CircleShape)
                        .testTag("horn_button")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                hornInput = true
                                while (true) {
                                    val e = awaitPointerEvent()
                                    val ch = e.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) break
                                    ch.consume()
                                }
                                hornInput = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Campaign,
                        contentDescription = "Dual-tone pressure horn",
                        tint = if (hornInput) ObsidianVoid else MarigoldAmber,
                        modifier = Modifier.size(24.dp)
                    )
                }

                GaugeClusterHud(
                    hud = hudSnapshot,
                    supportsFourWd = engine.vehicleId.supportsFourWd,
                    isManual = profile.transmissionMode == TransmissionMode.MANUAL,
                    onToggleDriveTrain = { engine.toggleDriveTrain() },
                    onShiftDown = { engine.shiftDown() },
                    onShiftUp = { engine.shiftUp() }
                )
            }

            // Main Left/Right Hand Driving Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                when (profile.controlScheme) {
                    ControlScheme.STEERING_WHEEL -> SteeringWheelControl(
                        onSteerChanged = { steerInput = it },
                        hapticsEnabled = profile.hapticsEnabled,
                        wheelSize = 148.dp
                    )
                    ControlScheme.ARROWS -> ArrowSteeringControls(
                        onSteerChanged = { steerInput = it }
                    )
                    ControlScheme.TILT -> Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianVoid.copy(alpha = 0.72f))
                            .border(1.dp, AlpineTeal, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("TILT ACTIVE", color = AlpineTeal, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                PedalControlCluster(
                    onThrottleChanged = { throttleInput = it },
                    onBrakeChanged = { brakeInput = it },
                    onHandbrakeChanged = { handbrakeInput = it }
                )
            }
        }

        // PAUSE OVERLAY
        if (paused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.80f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SlateCockpit)
                        .border(1.dp, BorderHairline, RoundedCornerShape(24.dp))
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("PAUSED", color = MarigoldAmber, fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp)
                    Text(
                        text = "${"%.2f".format(hudSnapshot.distanceKm)} km driven · +${hudSnapshot.coinsEarned} coins earned",
                        color = MistGray,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = { paused = false },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MarigoldAmber, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("RESUME", fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            engine.resetPlayerToRoad(0)
                            restartSeed++
                            paused = false
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("RESTART SESSION", color = ChalkWhite, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    OutlinedButton(
                        onClick = { onOpenGarage(hudSnapshot.coinsEarned, hudSnapshot.distanceKm) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Build, null, tint = AlpineTeal, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CUSTOMIZE IN GARAGE", color = AlpineTeal, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    OutlinedButton(
                        onClick = { onExit(hudSnapshot.coinsEarned, hudSnapshot.distanceKm, null) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("EXIT TO MENU", color = RhododendronCrimson, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }

        // RACE FINISH MODAL
        if (hudSnapshot.raceFinished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SlateCockpit)
                        .border(2.dp, MarigoldAmber, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("FINISH!", color = MarigoldAmber, fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp)
                    Text("Position #${hudSnapshot.position} of ${hudSnapshot.totalRacers}", color = ChalkWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Time: ${formatDriveTime(hudSnapshot.raceTimeSec)}", color = AlpineTeal, fontFamily = JetBrainsMono, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Earned +${hudSnapshot.coinsEarned} coins", color = MarigoldAmber, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Button(
                        onClick = {
                            onExit(hudSnapshot.coinsEarned, hudSnapshot.distanceKm, hudSnapshot.raceTimeSec)
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MarigoldAmber, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("CLAIM REWARDS", fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HudIconCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tag: String,
    tint: Color = ChalkWhite,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .testTag(tag)
            .clip(CircleShape)
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(20.dp))
    }
}

private fun formatDriveTime(sec: Float): String {
    val m = (sec / 60f).toInt()
    val s = (sec % 60f).toInt()
    val ms = ((sec - sec.toInt()) * 100f).toInt()
    return "%d:%02d.%02d".format(m, s, ms)
}
