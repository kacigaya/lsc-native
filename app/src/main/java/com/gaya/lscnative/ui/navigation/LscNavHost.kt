package com.gaya.lscnative.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.kit.theme.KitTheme
import app.kit.ui.StatusMessage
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
import com.gaya.lscnative.ui.theme.LscBrand
import kotlinx.serialization.Serializable

@Serializable
data object DevicesRoute : NavKey

@Serializable
data class DeviceRoute(val deviceId: String) : NavKey

@Serializable
data object AddDeviceRoute : NavKey

@Serializable
data object ScenesRoute : NavKey

@Serializable
data class SceneEditRoute(val sceneId: String?) : NavKey

@Serializable
data object SettingsRoute : NavKey

private enum class Tab(
    val route: NavKey,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int,
) {
    Devices(DevicesRoute, R.string.nav_devices, R.drawable.ic_lightbulb, R.drawable.ic_lightbulb_filled),
    Scenes(ScenesRoute, R.string.nav_scenes, R.drawable.ic_play_circle, R.drawable.ic_play_circle_filled),
    Settings(SettingsRoute, R.string.nav_settings, R.drawable.ic_settings, R.drawable.ic_settings_filled),
}

private const val DEVICES_PANES = "devices"
private const val SCENES_PANES = "scenes"

@Composable
fun LscNavHost() {
    val appGraph = AppGraph.get(LocalContext.current)
    LscNavHost(
        deviceRepository = appGraph.deviceRepository,
        sceneRepository = appGraph.sceneRepository,
        settingsRepository = appGraph.settingsRepository,
        accountExporter = appGraph.vendorAccountExporter,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun LscNavHost(
    deviceRepository: DeviceRepository,
    sceneRepository: SceneRepository,
    settingsRepository: SettingsRepository,
    accountExporter: VendorAccountExporter,
) {
    val themeViewModel: SettingsViewModel = viewModel(initializer = { SettingsViewModel(settingsRepository) })
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by themeViewModel.dynamicColor.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(DevicesRoute)
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = calculatePaneScaffoldDirective(adaptiveInfo)
    val twoPane = directive.maxHorizontalPartitions > 1
    val listDetail = rememberListDetailSceneStrategy<NavKey>(directive = directive)
    val currentTab = Tab.entries.lastOrNull { tab -> tab.route in backStack } ?: Tab.Devices
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)
    val onBar = suiteType == NavigationSuiteType.ShortNavigationBarCompact ||
        suiteType == NavigationSuiteType.ShortNavigationBarMedium
    val atTopLevel = Tab.entries.any { tab -> tab.route == backStack.last() }

    KitTheme(brand = LscBrand, themeMode = themeMode, dynamicColor = dynamicColor) {
        NavigationSuiteScaffold(
            navigationItems = {
                Tab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    NavigationSuiteItem(
                        selected = selected,
                        onClick = { backStack.selectTab(tab) },
                        icon = {
                            Icon(painterResource(if (selected) tab.selectedIcon else tab.icon), contentDescription = null)
                        },
                        label = { Text(stringResource(tab.label)) },
                        navigationSuiteType = suiteType,
                    )
                }
            },
            navigationSuiteType = if (onBar && !atTopLevel) NavigationSuiteType.None else suiteType,
        ) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                    rememberViewModelStoreNavEntryDecorator<NavKey>(),
                ),
                sceneStrategies = listOf(listDetail),
                entryProvider = entryProvider {
                    entry<DevicesRoute>(
                        metadata = ListDetailSceneStrategy.listPane(
                            sceneKey = DEVICES_PANES,
                            detailPlaceholder = {
                                StatusMessage(
                                    title = stringResource(R.string.devices_pick),
                                    modifier = Modifier.fillMaxSize(),
                                    icon = painterResource(R.drawable.ic_lightbulb),
                                )
                            },
                        ),
                    ) {
                        val homeViewModel: HomeViewModel = viewModel(initializer = { HomeViewModel(deviceRepository) })
                        HomeScreen(
                            viewModel = homeViewModel,
                            selectedDeviceId = (backStack.last() as? DeviceRoute)?.deviceId.takeIf { twoPane },
                            onAddDevice = { backStack.push(AddDeviceRoute) },
                            onDeviceClick = { deviceId -> backStack.showDetail<DeviceRoute>(DeviceRoute(deviceId)) },
                        )
                    }
                    entry<DeviceRoute>(metadata = ListDetailSceneStrategy.detailPane(DEVICES_PANES)) { route ->
                        val deviceViewModel: DeviceViewModel = viewModel(
                            initializer = { DeviceViewModel(route.deviceId, deviceRepository) },
                        )
                        DeviceScreen(
                            viewModel = deviceViewModel,
                            showBack = !twoPane,
                            onBack = { backStack.remove(route) },
                        )
                    }
                    entry<AddDeviceRoute> {
                        val addDeviceViewModel: AddDeviceViewModel = viewModel(
                            initializer = { AddDeviceViewModel(deviceRepository, accountExporter) },
                        )
                        AddDeviceScreen(viewModel = addDeviceViewModel, onBack = { backStack.remove(AddDeviceRoute) })
                    }
                    entry<ScenesRoute>(
                        metadata = ListDetailSceneStrategy.listPane(
                            sceneKey = SCENES_PANES,
                            detailPlaceholder = {
                                StatusMessage(
                                    title = stringResource(R.string.scenes_pick),
                                    modifier = Modifier.fillMaxSize(),
                                    icon = painterResource(R.drawable.ic_play_circle),
                                )
                            },
                        ),
                    ) {
                        val scenesViewModel: ScenesViewModel = viewModel(
                            initializer = { ScenesViewModel(sceneRepository) },
                        )
                        ScenesScreen(
                            viewModel = scenesViewModel,
                            onCreateScene = { backStack.showDetail<SceneEditRoute>(SceneEditRoute(null)) },
                            onEditScene = { sceneId -> backStack.showDetail<SceneEditRoute>(SceneEditRoute(sceneId)) },
                        )
                    }
                    entry<SceneEditRoute>(metadata = ListDetailSceneStrategy.detailPane(SCENES_PANES)) { route ->
                        val sceneEditViewModel: SceneEditViewModel = viewModel(
                            initializer = { SceneEditViewModel(sceneRepository, deviceRepository, route.sceneId) },
                        )
                        SceneEditScreen(
                            viewModel = sceneEditViewModel,
                            showBack = !twoPane,
                            onBack = { backStack.remove(route) },
                        )
                    }
                    entry<SettingsRoute> {
                        SettingsScreen(viewModel = themeViewModel)
                    }
                },
            )
        }
    }
}

private fun NavBackStack<NavKey>.selectTab(tab: Tab) {
    clear()
    add(DevicesRoute)
    if (tab.route != DevicesRoute) add(tab.route)
}

private fun NavBackStack<NavKey>.push(route: NavKey) {
    if (lastOrNull() != route) add(route)
}

private inline fun <reified T : NavKey> NavBackStack<NavKey>.showDetail(route: T) {
    if (lastOrNull() == route) return
    if (lastOrNull() is T) removeAt(lastIndex)
    add(route)
}
