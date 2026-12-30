package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameMode
import com.example.data.MapId
import com.example.data.PlayerProfileState
import com.example.data.TimeOfDay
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
fun HomeScreen(
    profile: PlayerProfileState,
    selectedTimeOfDay: TimeOfDay,
    onSelectTimeOfDay: (TimeOfDay) -> Unit,
    onStartDrive: (MapId, GameMode, TimeOfDay) -> Unit,
    onOpenGarage: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var selectedMap by remember { mutableStateOf(MapId.NEPALI_VILLAGE) }
    var selectedMode by remember { mutableStateOf(GameMode.FREE_CRUISE) }
    val activeVehicle = profile.selectedVehicle
    val activeMods = profile.activeMods
    val stats = remember(activeVehicle, activeMods) {
        VehicleSpecsCalculator.compute(activeVehicle, activeMods)
    }

    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_himal_1798605807954) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Hero Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .aspectRatio(16f / 9f)
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_himal_1798605807954,
                    contentDescription = stringResource(R.string.hero_banner_desc),
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.25f),
                                    ObsidianVoid.copy(alpha = 0.15f),
                                    ObsidianVoid.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                // Coins & Distance Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ObsidianVoid.copy(alpha = 0.72f))
                            .border(1.dp, MarigoldAmber.copy(alpha = 0.4f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "HIMALDRIVE",
                            color = MarigoldAmber,
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            letterSpacing = 1.6.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatChip(icon = Icons.Default.MonetizationOn, value = "${profile.coins}", tint = MarigoldAmber)
                        StatChip(icon = Icons.Default.Route, value = "${"%.1f".format(profile.totalDistanceKm)} km", tint = AlpineTeal)
                    }
                }

                // Title overlay bottom
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "CITY ROADS · NEPALI VILLAGES",
                        color = MarigoldAmber,
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Drive the Himalayas",
                        style = MaterialTheme.typography.displayMedium,
                        color = ChalkWhite
                    )
                }
            }
        }

        // Active Rig Live Preview Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenGarage)
                    .testTag("home_vehicle_card"),
                color = SlateCockpit,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderHairline, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1.1f)
                            .height(86.dp)
                    ) {
                        VehicleRenderer.drawVehicleSideProfile(
                            scope = this,
                            vehicleId = activeVehicle,
                            mods = activeMods,
                            centerX = size.width * 0.5f,
                            groundY = size.height * 0.86f,
                            scale = (size.width / 345f).coerceIn(0.45f, 0.78f),
                            lightsOn = true
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = activeVehicle.badge,
                            color = AlpineTeal,
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeVehicle.displayName,
                            color = ChalkWhite,
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 23.sp
                        )
                        Text(
                            text = "${stats.powerHp.toInt()} HP · ${activeMods.tireType.label} · ${activeMods.liftKit.label}",
                            color = MistGray,
                            fontSize = 11.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(Icons.Default.Build, null, tint = MarigoldAmber, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Customize in Garage", color = MarigoldAmber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Map Selection Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "SELECT TERRAIN",
                    color = MistGray,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(MapId.entries) { mapId ->
                        MapSelectionCard(
                            mapId = mapId,
                            selected = selectedMap == mapId,
                            onClick = {
                                selectedMap = mapId
                                onSelectTimeOfDay(mapId.defaultTimeOfDay)
                            }
                        )
                    }
                }
            }
        }

        // Game Mode & Time of Day Pickers
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "DRIVE MODE",
                    color = MistGray,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(GameMode.FREE_CRUISE, GameMode.CHECKPOINT_RACE, GameMode.AI_RIVALS).forEach { mode ->
                        val active = selectedMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) MarigoldAmber.copy(alpha = 0.20f) else SteelPanel)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) MarigoldAmber else BorderHairline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedMode = mode }
                                .testTag("mode_chip_${mode.name.lowercase()}")
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = mode.label,
                                    color = if (active) MarigoldAmber else ChalkWhite,
                                    fontFamily = BarlowCondensed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }

                // Time of Day quick chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WbSunny, null, tint = MistGray, modifier = Modifier.size(16.dp))
                    TimeOfDay.entries.forEach { tod ->
                        val active = selectedTimeOfDay == tod
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) AlpineTeal.copy(alpha = 0.22f) else SlateCockpit)
                                .border(1.dp, if (active) AlpineTeal else BorderHairline, RoundedCornerShape(50))
                                .clickable { onSelectTimeOfDay(tod) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = tod.label,
                                color = if (active) AlpineTeal else MistGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Primary Drive CTA + Multiplayer Quick Banner
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onStartDrive(selectedMap, selectedMode, selectedTimeOfDay) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("start_drive_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MarigoldAmber,
                        contentColor = ObsidianVoid
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "DRIVE ${selectedMap.displayName.uppercase()}",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        letterSpacing = 0.8.sp
                    )
                }

                // Multiplayer Lobby Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMultiplayer)
                        .testTag("open_multiplayer_card"),
                    color = SlateCockpit,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .border(1.dp, AlpineTeal.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(AlpineTeal.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Groups, null, tint = AlpineTeal)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LAN Cross-Platform Lobbies",
                                color = ChalkWhite,
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                            Text(
                                text = "Android & iOS Wi-Fi cruise & race · Open UDP protocol",
                                color = MistGray,
                                fontSize = 11.sp
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = AlpineTeal)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
        Text(value, color = ChalkWhite, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MapSelectionCard(
    mapId: MapId,
    selected: Boolean,
    onClick: () -> Unit
) {
    val imgRes = when (mapId) {
        MapId.CITY_ROADS -> R.drawable.img_map_city_1798605805800
        MapId.NEPALI_VILLAGE -> R.drawable.img_map_village_1798605806050
        MapId.OPEN_VALLEY_COMBINED -> R.drawable.img_multiplayer_convoy_1798605808028
    }
    val preview = if (LocalInspectionMode.current) painterResource(imgRes) else null

    Box(
        modifier = Modifier
            .width(228.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MarigoldAmber else BorderHairline,
                shape = RoundedCornerShape(18.dp)
            )
            .background(SlateCockpit)
            .clickable(onClick = onClick)
            .testTag("map_card_${mapId.name.lowercase()}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                AsyncImage(
                    model = imgRes,
                    contentDescription = mapId.displayName,
                    placeholder = preview,
                    error = preview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.85f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianVoid.copy(alpha = 0.78f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (mapId == MapId.CITY_ROADS) Icons.Default.Speed else Icons.Default.Terrain,
                        null,
                        tint = if (selected) MarigoldAmber else AlpineTeal,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(mapId.difficultyLabel, color = ChalkWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = mapId.lengthLabel,
                    color = MarigoldAmber,
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                )
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = mapId.displayName,
                    color = ChalkWhite,
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(mapId.surfaceSummary, color = MistGray, fontSize = 11.sp)
            }
        }
    }
}
