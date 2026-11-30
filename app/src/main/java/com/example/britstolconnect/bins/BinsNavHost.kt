package com.example.britstolconnect.bins

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import com.example.britstolconnect.bins.ui.BinsRoute
import com.example.britstolconnect.bins.ui.calendar.CalendarRoute
import com.example.britstolconnect.bins.ui.centres.CentresRoute
import com.example.britstolconnect.bins.ui.report.ReportRoute
import com.example.britstolconnect.bins.ui.setup.SetupRoute
import com.example.britstolconnect.bins.ui.welcome.WelcomeScreen
import com.example.britstolconnect.bins.ui.whichbin.WhichBinRoute
import kotlin.reflect.KClass

// ---- Destinations. @Serializable lets Navigation pass them around type-safely. ----
@Serializable data object BinsHomeDestination
@Serializable data object BinsCalendarDestination
@Serializable data object BinsWhichBinDestination
@Serializable data object BinsReportDestination
@Serializable data object BinsCentresDestination
@Serializable data object BinsSetupDestination
@Serializable data object BinsWelcomeDestination

/** The five tabs along the bottom. Setup and Welcome are full-screen, so they're not tabs. */
private enum class BinsTab(val label: String, val icon: ImageVector, val destination: Any, val routeClass: KClass<*>) {
    HOME("Home", Icons.Filled.Home, BinsHomeDestination, BinsHomeDestination::class),
    CALENDAR("Calendar", Icons.Filled.DateRange, BinsCalendarDestination, BinsCalendarDestination::class),
    WHICH_BIN("Which bin", Icons.Filled.Search, BinsWhichBinDestination, BinsWhichBinDestination::class),
    REPORT("Report", Icons.Filled.Warning, BinsReportDestination, BinsReportDestination::class),
    CENTRES("Centres", Icons.Filled.Place, BinsCentresDestination, BinsCentresDestination::class)
}

private fun NavDestination?.isOn(tab: BinsTab): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true

/** The bins feature: a bottom tab bar around a map of screens. */
@Composable
fun BinsNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showTabs = BinsTab.entries.any { currentDestination.isOn(it) }

    /** Switch tabs the standard Android way: one copy of each tab, and each tab remembers its scroll position. */
    fun openTab(tab: BinsTab) {
        navController.navigate(tab.destination) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val backToHome: () -> Unit = { navController.popBackStack(BinsHomeDestination, inclusive = false) }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showTabs) {
                NavigationBar {
                    BinsTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentDestination.isOn(tab),
                            onClick = { openTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BinsHomeDestination,
            // Each screen has its own top bar, so tell them the system bars are already handled here.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable<BinsHomeDestination> {
                BinsRoute(
                    onEditSetup = { navController.navigate(BinsSetupDestination) { launchSingleTop = true } },
                    onReportMissed = { openTab(BinsTab.REPORT) },
                    onWhichBin = { openTab(BinsTab.WHICH_BIN) },
                    onFirstLaunch = { navController.navigate(BinsWelcomeDestination) { launchSingleTop = true } }
                )
            }
            composable<BinsCalendarDestination> { CalendarRoute() }
            composable<BinsWhichBinDestination> { WhichBinRoute() }
            composable<BinsReportDestination> { ReportRoute() }
            composable<BinsCentresDestination> { CentresRoute() }

            composable<BinsWelcomeDestination> {
                WelcomeScreen(
                    onGetStarted = {
                        // Replace the walkthrough with setup, so Back from setup goes Home, not to the walkthrough.
                        navController.navigate(BinsSetupDestination) {
                            popUpTo(BinsWelcomeDestination) { inclusive = true }
                        }
                    }
                )
            }
            composable<BinsSetupDestination> {
                SetupRoute(onDone = backToHome)
            }
        }
    }
}
