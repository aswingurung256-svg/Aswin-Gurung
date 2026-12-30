package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameMode
import com.example.data.ScreenRoute
import com.example.ui.screens.DriveScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MultiplayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.HimalDriveTheme
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateCockpit
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HimalDriveTheme {
                HimalDriveApp()
            }
        }
    }
}

@Composable
private fun HimalDriveApp(vm: GameViewModel = viewModel()) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val route by vm.currentRoute.collectAsStateWithLifecycle()
    val session by vm.sessionConfig.collectAsStateWithLifecycle()
    val mpState by vm.multiplayerState.collectAsStateWithLifecycle()
    val timeOfDay by vm.selectedTimeOfDay.collectAsStateWithLifecycle()
    val banner by vm.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearBanner()
        }
    }

    if (route == ScreenRoute.DRIVE) {
        DriveScreen(
            profile = profile,
            session = session,
            mpState = mpState,
            multiplayerEngine = vm.multiplayerEngine,
            onExit = { coins, km, lapTime ->
                vm.recordSessionRewards(coins, km, session.mapId, lapTime)
                if (session.gameMode == GameMode.LAN_MULTIPLAYER) vm.leaveLanSession()
                vm.navigate(ScreenRoute.HOME)
            },
            onOpenGarage = { coins, km ->
                vm.recordSessionRewards(coins, km, null, null)
                if (session.gameMode == GameMode.LAN_MULTIPLAYER) vm.leaveLanSession()
                vm.navigate(ScreenRoute.GARAGE)
            }
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = SlateCockpit,
                    contentColor = MistGray
                ) {
                    val items = listOf(
                        Triple(ScreenRoute.HOME, R.string.nav_home, Pair(Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar)),
                        Triple(ScreenRoute.GARAGE, R.string.nav_garage, Pair(Icons.Filled.Build, Icons.Outlined.Build)),
                        Triple(ScreenRoute.MULTIPLAYER, R.string.nav_multiplayer, Pair(Icons.Filled.Groups, Icons.Outlined.Groups)),
                        Triple(ScreenRoute.SETTINGS, R.string.nav_settings, Pair(Icons.Filled.Settings, Icons.Outlined.Settings))
                    )
                    items.forEach { (dest, labelRes, icons) ->
                        val selected = route == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { vm.navigate(dest) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) icons.first else icons.second,
                                    contentDescription = stringResource(labelRes)
                                )
                            },
                            label = { Text(stringResource(labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ObsidianVoid,
                                selectedTextColor = MarigoldAmber,
                                indicatorColor = MarigoldAmber,
                                unselectedIconColor = MistGray,
                                unselectedTextColor = MistGray
                            ),
                            modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (route) {
                    ScreenRoute.HOME -> HomeScreen(
                        profile = profile,
                        selectedTimeOfDay = timeOfDay,
                        onSelectTimeOfDay = vm::setTimeOfDay,
                        onStartDrive = { mapId, mode, tod ->
                            vm.launchDrive(mapId, mode, tod)
                        },
                        onOpenGarage = { vm.navigate(ScreenRoute.GARAGE) },
                        onOpenMultiplayer = { vm.navigate(ScreenRoute.MULTIPLAYER) },
                        contentPadding = innerPadding
                    )
                    ScreenRoute.GARAGE -> GarageScreen(
                        profile = profile,
                        onSelectVehicle = vm::selectVehicle,
                        onUnlockVehicle = vm::unlockVehicle,
                        onSaveMods = vm::saveMods,
                        onDriveNow = {
                            vm.launchDrive(session.mapId, GameMode.FREE_CRUISE, timeOfDay)
                        },
                        onBack = vm::navigateBack,
                        contentPadding = innerPadding
                    )
                    ScreenRoute.MULTIPLAYER -> MultiplayerScreen(
                        mpState = mpState,
                        onStartDiscovery = vm::startLanDiscovery,
                        onHostLobby = vm::hostLanLobby,
                        onJoinLobby = vm::joinLanLobby,
                        onLaunchAiConvoy = { mapId ->
                            vm.launchDrive(mapId, GameMode.AI_RIVALS, mapId.defaultTimeOfDay)
                        },
                        onBack = vm::navigateBack,
                        contentPadding = innerPadding
                    )
                    ScreenRoute.SETTINGS -> SettingsScreen(
                        profile = profile,
                        onUpdateSettings = vm::updateSettings,
                        onResetProgress = vm::resetProgress,
                        onBack = vm::navigateBack,
                        contentPadding = innerPadding
                    )
                    ScreenRoute.DRIVE -> Unit
                }
            }
        }
    }
}
