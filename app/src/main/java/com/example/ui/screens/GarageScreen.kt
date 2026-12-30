package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BumperType
import com.example.data.ExhaustStage
import com.example.data.LiftKit
import com.example.data.LiveryStyle
import com.example.data.PlayerProfileState
import com.example.data.RoofSetup
import com.example.data.TireType
import com.example.data.VehicleId
import com.example.data.VehicleModConfig
import com.example.data.VehiclePaint
import com.example.data.VehicleSpecsCalculator
import com.example.ui.render.VehicleRenderer
import com.example.ui.theme.AlpineTeal
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateCockpit
import com.example.ui.theme.SteelPanel

@Composable
fun GarageScreen(
    profile: PlayerProfileState,
    onSelectVehicle: (VehicleId) -> Unit,
    onUnlockVehicle: (VehicleId) -> Unit,
    onSaveMods: (VehicleId, VehicleModConfig) -> Unit,
    onDriveNow: () -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    BackHandler { onBack() }

    val activeVehicle = profile.selectedVehicle
    var draftMods by remember(activeVehicle) {
        mutableStateOf(profile.vehicleMods[activeVehicle] ?: VehicleSpecsCalculator.defaultModFor(activeVehicle))
    }
    LaunchedEffect(activeVehicle, profile.vehicleMods) {
        draftMods = profile.vehicleMods[activeVehicle] ?: VehicleSpecsCalculator.defaultModFor(activeVehicle)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Paint", "Body", "Off-Road", "Tune")
    val stats = remember(activeVehicle, draftMods) {
        VehicleSpecsCalculator.compute(activeVehicle, draftMods)
    }
    val unlocked = activeVehicle in profile.unlockedVehicles

    val inf = rememberInfiniteTransition(label = "garageBob")
    val bobY by inf.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "bob"
    )
    val wheelDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(16000), RepeatMode.Restart),
        label = "spin"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("CUSTOM GARAGE", color = MarigoldAmber, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(activeVehicle.displayName, color = ChalkWhite, fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SteelPanel)
                        .border(1.dp, MarigoldAmber.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.MonetizationOn, null, tint = MarigoldAmber, modifier = Modifier.size(16.dp))
                    Text("${profile.coins}", color = ChalkWhite, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Vehicle Selector Strip
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(VehicleId.entries) { vid ->
                    val isSelected = vid == activeVehicle
                    val isUnlocked = vid in profile.unlockedVehicles
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) MarigoldAmber.copy(alpha = 0.18f) else SlateCockpit)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MarigoldAmber else BorderHairline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                if (isUnlocked) onSelectVehicle(vid) else onUnlockVehicle(vid)
                            }
                            .testTag("garage_vehicle_${vid.name.lowercase()}")
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(vid.badge, color = if (isUnlocked) AlpineTeal else MarigoldAmber, fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            if (!isUnlocked) Icon(Icons.Default.Lock, null, tint = MarigoldAmber, modifier = Modifier.size(11.dp))
                        }
                        Text(vid.displayName, color = ChalkWhite, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        if (!isUnlocked) {
                            Text("Unlock ${vid.unlockCost}c", color = MarigoldAmber, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Live Interactive Garage Studio Showcase Canvas
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(190.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1A222D), Color(0xFF12171E), Color(0xFF0B0E12))
                        )
                    )
                    .border(1.dp, BorderHairline, RoundedCornerShape(22.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Studio floor reflection line
                    val floorY = size.height * 0.80f
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, AlpineTeal.copy(alpha = 0.45f), Color.Transparent)),
                        start = Offset(0f, floorY),
                        end = Offset(size.width, floorY),
                        strokeWidth = 2f
                    )
                    // Spotlight glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(MarigoldAmber.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.35f),
                            radius = size.width * 0.45f
                        ),
                        radius = size.width * 0.45f,
                        center = Offset(size.width * 0.5f, size.height * 0.35f)
                    )

                    VehicleRenderer.drawVehicleSideProfile(
                        scope = this,
                        vehicleId = activeVehicle,
                        mods = draftMods,
                        centerX = size.width * 0.5f,
                        groundY = floorY,
                        scale = (size.width / 350f).coerceIn(0.75f, 1.25f),
                        bobOffsetY = bobY,
                        wheelSpinDeg = wheelDeg,
                        lightsOn = true
                    )
                }
                // Live License Plate Tag
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (draftMods.livery == LiveryStyle.TAXI_STRIPE) Color(0xFF111827) else Color(0xFFDC2626))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = draftMods.plateNumber.ifBlank { activeVehicle.defaultPlate },
                        color = ChalkWhite,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = "${stats.massKg.toInt()} kg · ${stats.powerHp.toInt()} HP · ${stats.torqueNm.toInt()} Nm",
                    color = MistGray,
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                )
            }
        }

        // Animated Performance Bars
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateCockpit)
                    .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatBar("POWER", stats.powerRating, "${stats.powerHp.toInt()} HP", MarigoldAmber, Modifier.weight(1f))
                    StatBar("TOP SPEED", stats.speedRating, "${stats.topSpeedKmh.toInt()} km/h", AlpineTeal, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatBar("ROAD GRIP", stats.gripRating, "${(stats.asphaltGrip * 100).toInt()}%", ChalkWhite, Modifier.weight(1f))
                    StatBar("OFF-ROAD", stats.offRoadRating, "${(stats.offRoadGrip * 100).toInt()}%", MarigoldAmber, Modifier.weight(1f))
                }
            }
        }

        // Customization Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SlateCockpit)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) MarigoldAmber else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .testTag("garage_tab_${title.lowercase()}")
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title.uppercase(),
                            color = if (active) ObsidianVoid else MistGray,
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // Active Tab Modification Options
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SlateCockpit)
                    .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        // Paint swatches
                        Text("BODY PAINT", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(VehiclePaint.entries) { paint ->
                                val active = draftMods.paintId == paint.id
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(paint.color)
                                        .border(if (active) 3.dp else 1.dp, if (active) MarigoldAmber else Color.White.copy(alpha = 0.3f), CircleShape)
                                        .clickable { draftMods = draftMods.copy(paintId = paint.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (active) {
                                        Icon(
                                            Icons.Default.Check,
                                            null,
                                            tint = if (paint == VehiclePaint.WHITE || paint == VehiclePaint.TAXI_GOLD) ObsidianVoid else ChalkWhite
                                        )
                                    }
                                }
                            }
                        }
                        Text("LIVERY DECAL", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OptionChips(LiveryStyle.entries, draftMods.livery, { it.label }) {
                            draftMods = draftMods.copy(livery = it)
                        }
                        Text("NEPALI LICENSE PLATE", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = draftMods.plateNumber,
                            onValueChange = { draftMods = draftMods.copy(plateNumber = it.uppercase().take(15)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MarigoldAmber,
                                unfocusedBorderColor = BorderHairline,
                                focusedTextColor = ChalkWhite,
                                unfocusedTextColor = ChalkWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    1 -> {
                        Text("FRONT BUMPER / BULLBAR", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OptionChips(BumperType.entries, draftMods.bumperType, { it.label }) {
                            draftMods = draftMods.copy(bumperType = it)
                        }
                        Text("ROOF / CAMPER BED SETUP", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OptionChips(RoofSetup.entries, draftMods.roofSetup, { it.label }) {
                            draftMods = draftMods.copy(roofSetup = it)
                        }
                        ToggleRow("LED Roof Light Bar", "Brighter night beams on mountain roads", draftMods.ledLightBar) {
                            draftMods = draftMods.copy(ledLightBar = it)
                        }
                    }
                    2 -> {
                        Text("SUSPENSION LIFT KIT", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OptionChips(LiftKit.entries, draftMods.liftKit, { it.label }) {
                            draftMods = draftMods.copy(liftKit = it)
                        }
                        Text("TIRES & TREAD", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OptionChips(TireType.entries, draftMods.tireType, { it.label }) {
                            draftMods = draftMods.copy(tireType = it)
                        }
                        Text("EXHAUST / TURBO STAGE", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        OptionChips(ExhaustStage.entries, draftMods.exhaustStage, { it.label }) {
                            draftMods = draftMods.copy(exhaustStage = it)
                        }
                        ToggleRow("Snorkel Air Intake", "Protects engine in river stream crossings", draftMods.snorkel) {
                            draftMods = draftMods.copy(snorkel = it)
                        }
                    }
                    3 -> {
                        TuneSlider("Steering Sensitivity", draftMods.steeringSensitivity, 0.6f..1.5f, "${"%.2f".format(draftMods.steeringSensitivity)}x") {
                            draftMods = draftMods.copy(steeringSensitivity = it)
                        }
                        TuneSlider("Suspension Stiffness", draftMods.suspensionStiffness, 0.7f..1.4f, "${(draftMods.suspensionStiffness * 100).toInt()}%") {
                            draftMods = draftMods.copy(suspensionStiffness = it)
                        }
                        TuneSlider("Tire Pressure (Mud ↔ Road)", draftMods.tirePressurePsi, 18f..42f, "${draftMods.tirePressurePsi.toInt()} PSI") {
                            draftMods = draftMods.copy(tirePressurePsi = it)
                        }
                        TuneSlider("Front Brake Bias", draftMods.brakeBias, 0.45f..0.78f, "${(draftMods.brakeBias * 100).toInt()}% F") {
                            draftMods = draftMods.copy(brakeBias = it)
                        }
                    }
                }
            }
        }

        // Save & Drive Actions
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveMods(activeVehicle, draftMods) },
                    enabled = unlocked,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("save_mods_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Save, null, tint = AlpineTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SAVE BUILD", color = AlpineTeal, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Button(
                    onClick = {
                        if (unlocked) {
                            onSaveMods(activeVehicle, draftMods)
                            onDriveNow()
                        } else {
                            onUnlockVehicle(activeVehicle)
                        }
                    },
                    modifier = Modifier.weight(1.2f).height(52.dp).testTag("garage_drive_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MarigoldAmber, contentColor = ObsidianVoid)
                ) {
                    Icon(if (unlocked) Icons.Default.PlayArrow else Icons.Default.Lock, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (unlocked) "DRIVE NOW" else "UNLOCK ${activeVehicle.unlockCost}c",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float, readout: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = MistGray, fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(readout, color = ChalkWhite, fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianVoid)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun <T> OptionChips(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { item ->
            val active = item == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) MarigoldAmber.copy(alpha = 0.22f) else SteelPanel)
                    .border(1.dp, if (active) MarigoldAmber else BorderHairline, RoundedCornerShape(10.dp))
                    .clickable { onSelect(item) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = label(item),
                    color = if (active) MarigoldAmber else ChalkWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = ChalkWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = MistGray, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = AlpineTeal, checkedThumbColor = ObsidianVoid)
        )
    }
}

@Composable
private fun TuneSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = ChalkWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(readout, color = MarigoldAmber, fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = MarigoldAmber, activeTrackColor = MarigoldAmber, inactiveTrackColor = SteelPanel)
        )
    }
}
