package com.weldrite.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.window.core.layout.WindowSizeClass
import com.weldrite.app.core.AppContainer
import com.weldrite.app.ui.components.OfflineBanner
import com.weldrite.app.ui.navigation.TopLevelDestination
import com.weldrite.app.ui.navigation.WeldriteNavHost

/**
 * App shell: offline banner, adaptive navigation (bottom bar on phones, rail on tablets) and
 * the navigation graph. Phones hide the bar on detail screens to give content the space.
 */
@Composable
fun WeldriteApp(container: AppContainer, navController: NavHostController) {
    val online by container.networkMonitor.isOnline.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val currentTop = TopLevelDestination.entries.firstOrNull { top ->
        destination?.hierarchy?.any { it.hasRoute(top.route::class) } == true
    }
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val wide = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val layoutType = if (currentTop != null || wide) {
        NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)
    } else {
        NavigationSuiteType.None
    }

    Column {
        OfflineBanner(offline = !online)
        NavigationSuiteScaffold(
            layoutType = layoutType,
            // The banner already covers the status bar while it is showing.
            modifier = if (!online) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier,
            navigationSuiteItems = {
                TopLevelDestination.entries.forEach { top ->
                    val selected = top == currentTop
                    item(
                        selected = selected,
                        onClick = { navController.navigateToTopLevel(top) },
                        icon = { Icon(if (selected) top.selectedIcon else top.icon, contentDescription = null) },
                        label = { Text(stringResource(top.label)) },
                    )
                }
            },
        ) {
            WeldriteNavHost(navController, container)
        }
    }
}

/** Switches tabs keeping one copy of each, and restores each tab's scroll and back stack. */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
