package com.gaya.lscnative.ui.navigation

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gaya.lscnative.R
import com.gaya.lscnative.core.export.VendorAccountExporter
import com.gaya.lscnative.data.DeviceRepository
import com.gaya.lscnative.data.SceneRepository
import com.gaya.lscnative.data.SettingsRepository
import com.gaya.lscnative.di.AppGraph
import com.gaya.lscnative.ui.screens.adddevice.AddDeviceScreen
import com.gaya.lscnative.ui.screens.adddevice.AddDeviceViewModel
import com.gaya.lscnative.ui.screens.device.DeviceScreen
import com.gaya.lscnative.ui.screens.device.DeviceViewModel
import com.gaya.lscnative.ui.screens.home.HomeScreen
import com.gaya.lscnative.ui.screens.home.HomeViewModel
import com.gaya.lscnative.ui.screens.scenes.SceneEditScreen
import com.gaya.lscnative.ui.screens.scenes.SceneEditViewModel
import com.gaya.lscnative.ui.screens.scenes.ScenesScreen
import com.gaya.lscnative.ui.screens.scenes.ScenesViewModel
import com.gaya.lscnative.ui.screens.settings.SettingsScreen
import com.gaya.lscnative.ui.screens.settings.SettingsViewModel
import app.kit.theme.KitTheme
import app.kit.theme.Space
import app.kit.ui.FloatingNavBar
import com.gaya.lscnative.ui.theme.LscBrand

object Routes {
    const val Home = "home"
    const val DevicePattern = "device/{deviceId}"
    const val AddDevice = "add"
    const val Scenes = "scenes"
    const val SceneEditPattern = "scene-edit/{sceneId}"
    const val NewSceneId = "new"
    const val Settings = "settings"

    fun device(deviceId: String): String = "device/${Uri.encode(deviceId)}"

    fun sceneEdit(sceneId: String): String = "scene-edit/${Uri.encode(sceneId)}"
}

private data class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.Home, R.string.nav_devices, Icons.Filled.Home),
    TopLevelDestination(Routes.Scenes, R.string.nav_scenes, Icons.Filled.PlayArrow),
    TopLevelDestination(Routes.Settings, R.string.nav_settings, Icons.Filled.Settings),
)

private val topLevelRoutes = topLevelDestinations.map { destination -> destination.route }.toSet()

@Composable
fun LscNavHost() {
    val appGraph = AppGraph.get(LocalContext.current)
    LscNavHost(
        navController = rememberNavController(),
        deviceRepository = appGraph.deviceRepository,
        sceneRepository = appGraph.sceneRepository,
        settingsRepository = appGraph.settingsRepository,
        accountExporter = appGraph.vendorAccountExporter,
    )
}

@Composable
fun LscNavHost(
    navController: NavHostController,
    deviceRepository: DeviceRepository,
    sceneRepository: SceneRepository,
    settingsRepository: SettingsRepository,
    accountExporter: VendorAccountExporter,
) {
    val themeViewModel: SettingsViewModel = viewModel(
        initializer = { SettingsViewModel(settingsRepository) },
    )
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by themeViewModel.dynamicColor.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    KitTheme(
        brand = LscBrand,
        themeMode = themeMode,
        dynamicColor = dynamicColor,
    ) {
        Scaffold(
            bottomBar = {
                if (currentRoute in topLevelRoutes) {
                    LscBottomNavigation(
                        currentRoute = currentRoute,
                        navController = navController,
                    )
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.Home,
                modifier = Modifier.padding(innerPadding),
            ) {
                composable(Routes.Home) {
                    val homeViewModel: HomeViewModel = viewModel(
                        initializer = { HomeViewModel(deviceRepository) },
                    )
                    HomeScreen(
                        viewModel = homeViewModel,
                        onAddDevice = {
                            navController.navigate(Routes.AddDevice) { launchSingleTop = true }
                        },
                        onDeviceClick = { deviceId ->
                            navController.navigate(Routes.device(deviceId))
                        },
                    )
                }
                composable(
                    route = Routes.DevicePattern,
                    arguments = listOf(navArgument("deviceId") { type = NavType.StringType }),
                ) { entry ->
                    val deviceId = entry.arguments?.getString("deviceId").orEmpty()
                    val deviceViewModel: DeviceViewModel = viewModel(
                        initializer = { DeviceViewModel(deviceId, deviceRepository) },
                    )
                    DeviceScreen(
                        viewModel = deviceViewModel,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.AddDevice) {
                    val addDeviceViewModel: AddDeviceViewModel = viewModel(
                        initializer = { AddDeviceViewModel(deviceRepository, accountExporter) },
                    )
                    AddDeviceScreen(
                        viewModel = addDeviceViewModel,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.Scenes) {
                    val scenesViewModel: ScenesViewModel = viewModel(
                        initializer = { ScenesViewModel(sceneRepository, deviceRepository) },
                    )
                    ScenesScreen(
                        viewModel = scenesViewModel,
                        onCreateScene = {
                            navController.navigate(Routes.sceneEdit(Routes.NewSceneId)) {
                                launchSingleTop = true
                            }
                        },
                        onEditScene = { sceneId ->
                            navController.navigate(Routes.sceneEdit(sceneId))
                        },
                    )
                }
                composable(
                    route = Routes.SceneEditPattern,
                    arguments = listOf(navArgument("sceneId") { type = NavType.StringType }),
                ) { entry ->
                    val sceneIdArg = entry.arguments?.getString("sceneId").orEmpty()
                    val sceneId = if (sceneIdArg == Routes.NewSceneId) null else sceneIdArg
                    val sceneEditViewModel: SceneEditViewModel = viewModel(
                        initializer = {
                            SceneEditViewModel(sceneRepository, deviceRepository, sceneId)
                        },
                    )
                    SceneEditScreen(
                        viewModel = sceneEditViewModel,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.Settings) {
                    val settingsViewModel: SettingsViewModel = viewModel(
                        initializer = { SettingsViewModel(settingsRepository) },
                    )
                    SettingsScreen(viewModel = settingsViewModel)
                }
            }
        }
    }
}

@Composable
private fun LscBottomNavigation(
    currentRoute: String?,
    navController: NavHostController,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = Space.S16),
        contentAlignment = Alignment.Center,
    ) {
        FloatingNavBar(
            tabs = topLevelDestinations.map { destination ->
                Triple(
                    destination.route,
                    stringResource(destination.labelRes),
                    @Composable { Icon(destination.icon, contentDescription = null) },
                )
            },
            selected = currentRoute,
            onSelect = { route ->
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
        )
    }
}
