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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameraMode
import com.example.data.ControlScheme
import com.example.data.MapId
import com.example.data.PlayerProfileState
import com.example.data.TransmissionMode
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
import com.example.ui.theme.SteelPanel

@Composable
fun SettingsScreen(
    profile: PlayerProfileState,
    onUpdateSettings: (
        driverName: String?,
        controlScheme: ControlScheme?,
        transmissionMode: TransmissionMode?,
        preferredCamera: CameraMode?,
        soundEnabled: Boolean?,
        hapticsEnabled: Boolean?
    ) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    BackHandler { onBack() }

    var nameInput by remember(profile.driverName) { mutableStateOf(profile.driverName) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("DRIVER & CONTROLS", color = MarigoldAmber, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Settings", color = ChalkWhite, fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)
            }
        }

        // Driver Profile Name
        item {
            SettingCard("DRIVER CALLSIGN") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(18) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MarigoldAmber,
                            unfocusedBorderColor = BorderHairline,
                            focusedTextColor = ChalkWhite,
                            unfocusedTextColor = ChalkWhite
                        ),
                        modifier = Modifier.weight(1f).testTag("driver_name_input")
                    )
                    TextButton(
                        onClick = { onUpdateSettings(nameInput, null, null, null, null, null) }
                    ) {
                        Text("SAVE", color = MarigoldAmber, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }

        // Steering Control Scheme
        item {
            SettingCard("STEERING CONTROL") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ControlScheme.entries.forEach { scheme ->
                        ChoiceChip(
                            label = scheme.label,
                            active = profile.controlScheme == scheme,
                            modifier = Modifier.weight(1f).testTag("control_${scheme.name.lowercase()}")
                        ) {
                            onUpdateSettings(null, scheme, null, null, null, null)
                        }
                    }
                }
            }
        }

        // Transmission & Default Camera
        item {
            SettingCard("TRANSMISSION & CAMERA") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TransmissionMode.entries.forEach { mode ->
                            ChoiceChip(
                                label = mode.label,
                                active = profile.transmissionMode == mode,
                                modifier = Modifier.weight(1f)
                            ) {
                                onUpdateSettings(null, null, mode, null, null, null)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CameraMode.entries.forEach { cam ->
                            ChoiceChip(
                                label = cam.label,
                                active = profile.preferredCamera == cam,
                                modifier = Modifier.weight(1f)
                            ) {
                                onUpdateSettings(null, null, null, cam, null, null)
                            }
                        }
                    }
                }
            }
        }

        // Audio & Haptics
        item {
            SettingCard("IMMERSION") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSwitchRow("Engine Audio & Pressure Horn", "Procedural RPM sound & Nepali dual-tone horn", profile.soundEnabled) {
                        onUpdateSettings(null, null, null, null, it, null)
                    }
                    SettingSwitchRow("Steering Wheel Haptics", "Subtle click feedback at center and full lock", profile.hapticsEnabled) {
                        onUpdateSettings(null, null, null, null, null, it)
                    }
                }
            }
        }

        // Best Lap Times
        item {
            SettingCard("BEST RACE TIMES") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MapId.entries.forEach { mid ->
                        val sec = profile.bestTimesSec[mid]
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(mid.displayName, color = ChalkWhite, fontSize = 13.sp)
                            Text(
                                text = if (sec != null) formatTime(sec) else "—",
                                color = if (sec != null) AlpineTeal else MistGray,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Reset Button
        item {
            OutlinedButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.fillMaxWidth().testTag("reset_progress_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("RESET GARAGE & RECORDS", color = RhododendronCrimson, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = SlateCockpit,
            title = { Text("Reset all progress?", color = ChalkWhite) },
            text = { Text("This restores default vehicles, paints, tuning, coins, and lap records.", color = MistGray) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetProgress()
                }) {
                    Text("RESET", color = RhododendronCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("CANCEL", color = ChalkWhite)
                }
            }
        )
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SlateCockpit)
            .border(1.dp, BorderHairline, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, color = MistGray, fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        content()
    }
}

@Composable
private fun ChoiceChip(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) MarigoldAmber.copy(alpha = 0.22f) else SteelPanel)
            .border(1.dp, if (active) MarigoldAmber else BorderHairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) MarigoldAmber else ChalkWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = ChalkWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = MistGray, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = AlpineTeal, checkedThumbColor = ObsidianVoid)
        )
    }
}

private fun formatTime(totalSec: Float): String {
    val m = (totalSec / 60f).toInt()
    val s = (totalSec % 60f).toInt()
    val ms = ((totalSec - totalSec.toInt()) * 100f).toInt()
    return "%d:%02d.%02d".format(m, s, ms)
}
