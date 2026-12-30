package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.network.DiscoveredLobby
import com.example.network.LanMultiplayerEngine
import com.example.network.MultiplayerSessionState
import com.example.ui.theme.AlpineTeal
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.IosSilver
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateCockpit
import com.example.ui.theme.SteelPanel

@Composable
fun MultiplayerScreen(
    mpState: MultiplayerSessionState,
    onStartDiscovery: () -> Unit,
    onHostLobby: (MapId) -> Unit,
    onJoinLobby: (String, String, MapId) -> Unit,
    onLaunchAiConvoy: (MapId) -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    BackHandler { onBack() }

    var selectedMap by remember { mutableStateOf(MapId.OPEN_VALLEY_COMBINED) }
    var manualIp by remember { mutableStateOf("") }
    var showProtocolSpec by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onStartDiscovery()
    }

    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_multiplayer_convoy_1798605808028) else null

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
        // Convoy Banner Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(16f / 8f)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_multiplayer_convoy_1798605808028,
                    contentDescription = stringResource(R.string.multiplayer_convoy_desc),
                    placeholder = preview,
                    error = preview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.92f))))
                )
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Wifi, null, tint = AlpineTeal, modifier = Modifier.size(16.dp))
                        Text("CROSS-PLATFORM LAN · PORT ${mpState.port}", color = AlpineTeal, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("Multiplayer Lobbies", color = ChalkWhite, fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
                }
            }
        }

        // Transparent notice about cloud Firebase setup
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SteelPanel)
                    .border(1.dp, MarigoldAmber.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.CloudOff, null, tint = MarigoldAmber, modifier = Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Internet Cloud Lobbies Unavailable", color = ChalkWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "Firebase cloud setup was declined, so internet-wide matchmaking isn't active. Use real Wi-Fi / Hotspot LAN below to connect Android & iOS devices directly on port 7788, or launch an AI Convoy Race.",
                        color = MistGray,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Local Device IP & Map Picker + Host Action
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SlateCockpit)
                    .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Router, null, tint = AlpineTeal, modifier = Modifier.size(18.dp))
                        Text("Your IP:", color = MistGray, fontSize = 12.sp)
                        Text(mpState.localIp, color = ChalkWhite, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AndroidGreen.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("ANDROID", color = AndroidGreen, fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text("LOBBY MAP", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MapId.entries.forEach { mid ->
                        val active = selectedMap == mid
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MarigoldAmber.copy(alpha = 0.22f) else SteelPanel)
                                .border(1.dp, if (active) MarigoldAmber else BorderHairline, RoundedCornerShape(10.dp))
                                .clickable { selectedMap = mid }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (mid) {
                                    MapId.CITY_ROADS -> "City"
                                    MapId.NEPALI_VILLAGE -> "Village"
                                    MapId.OPEN_VALLEY_COMBINED -> "Open World"
                                },
                                color = if (active) MarigoldAmber else ChalkWhite,
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                Button(
                    onClick = { onHostLobby(selectedMap) },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("host_lan_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MarigoldAmber, contentColor = ObsidianVoid)
                ) {
                    Icon(Icons.Default.Groups, null)
                    Spacer(Modifier.width(8.dp))
                    Text("HOST OPEN-WORLD LOBBY", fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                }

                // Manual Join by IP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualIp,
                        onValueChange = { manualIp = it },
                        placeholder = { Text("Host IP (e.g. 192.168.1.12)", fontSize = 12.sp, color = MistGray) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AlpineTeal,
                            unfocusedBorderColor = BorderHairline,
                            focusedTextColor = ChalkWhite,
                            unfocusedTextColor = ChalkWhite
                        ),
                        modifier = Modifier.weight(1f).testTag("manual_ip_input")
                    )
                    Button(
                        onClick = {
                            if (manualIp.isNotBlank()) onJoinLobby(manualIp, "LAN", selectedMap)
                        },
                        enabled = manualIp.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AlpineTeal, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(52.dp).testTag("join_manual_ip_button")
                    ) {
                        Text("JOIN", fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                }
            }
        }

        // Discovered LAN Lobbies List
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DISCOVERED WI-FI LOBBIES", color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onStartDiscovery() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Refresh, null, tint = AlpineTeal, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan", color = AlpineTeal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (mpState.discoveredLobbies.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateCockpit)
                        .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Info, null, tint = MistGray)
                    Text(mpState.statusText, color = ChalkWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Connect another Android or iOS device to the same Wi-Fi/hotspot and host a lobby.",
                        color = MistGray,
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            items(mpState.discoveredLobbies) { lobby ->
                LobbyRow(lobby) {
                    onJoinLobby(lobby.hostIp, lobby.roomCode, lobby.mapId)
                }
            }
        }

        // Cross-platform iOS Companion JSON Spec & Local AI Convoy Practice
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onLaunchAiConvoy(selectedMap) },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("launch_ai_convoy_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("PRACTICE VS AI CONVOY (${selectedMap.displayName.uppercase()})", color = MarigoldAmber, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SlateCockpit)
                        .border(1.dp, BorderHairline, RoundedCornerShape(14.dp))
                        .clickable { showProtocolSpec = !showProtocolSpec }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Code, null, tint = AlpineTeal, modifier = Modifier.size(18.dp))
                        Text("Android + iOS UDP JSON Protocol", color = ChalkWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(if (showProtocolSpec) "Hide" else "View", color = AlpineTeal, fontSize = 12.sp)
                }

                if (showProtocolSpec) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0E12))
                            .border(1.dp, AlpineTeal.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = LanMultiplayerEngine.PROTOCOL_SPEC_SUMMARY.trim(),
                            color = ChalkWhite.copy(alpha = 0.88f),
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyRow(lobby: DiscoveredLobby, onJoin: () -> Unit) {
    val isIos = lobby.hostPlatform.equals("ios", ignoreCase = true)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SlateCockpit)
            .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onJoin)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background((if (isIos) IosSilver else AndroidGreen).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(if (isIos) "iOS" else "AND", color = if (isIos) IosSilver else AndroidGreen, fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("${lobby.hostName} · ${lobby.roomCode}", color = ChalkWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("${lobby.mapId.displayName} · ${lobby.hostIp} · ${lobby.playerCount} drivers", color = MistGray, fontSize = 11.sp)
        }
        Text("JOIN", color = AlpineTeal, fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
    }
}
