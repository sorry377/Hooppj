package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.RootViewModel
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.theme.RootForgeTheme
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_APPS = "apps"
const val ROUTE_GUIDE = "guide"
const val ROUTE_LOGS = "logs"

private data class NavDestinationItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val navItems =
  listOf(
    NavDestinationItem(
      route = ROUTE_DASHBOARD,
      labelRes = R.string.nav_dashboard,
      selectedIcon = Icons.Filled.Shield,
      unselectedIcon = Icons.Outlined.Shield,
      testTag = "nav_dashboard",
    ),
    NavDestinationItem(
      route = ROUTE_APPS,
      labelRes = R.string.nav_apps,
      selectedIcon = Icons.Filled.Apps,
      unselectedIcon = Icons.Outlined.Apps,
      testTag = "nav_apps",
    ),
    NavDestinationItem(
      route = ROUTE_GUIDE,
      labelRes = R.string.nav_guide,
      selectedIcon = Icons.Filled.MenuBook,
      unselectedIcon = Icons.Outlined.MenuBook,
      testTag = "nav_guide",
    ),
    NavDestinationItem(
      route = ROUTE_LOGS,
      labelRes = R.string.nav_logs,
      selectedIcon = Icons.Filled.History,
      unselectedIcon = Icons.Outlined.History,
      testTag = "nav_logs",
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val context = LocalContext.current
      val rootViewModel: RootViewModel = viewModel(factory = RootViewModel.factory(context))
      val uiState by rootViewModel.uiState.collectAsStateWithLifecycle()

      RootForgeTheme(darkTheme = uiState.darkThemeEnabled) {
        RootForgeApp(viewModel = rootViewModel)
      }
    }
  }
}

@Composable
fun RootForgeApp(viewModel: RootViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val cs = MaterialTheme.colorScheme

  fun navigateTo(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = cs.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = cs.surface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              val label = stringResource(item.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTo(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(text = label, maxLines = 1) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = cs.primary,
                    selectedTextColor = cs.primary,
                    indicatorColor = cs.primaryContainer,
                    unselectedIconColor = cs.onSurfaceVariant,
                    unselectedTextColor = cs.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail(containerColor = cs.surface) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              val label = stringResource(item.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(text = label, maxLines = 1) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = cs.primary,
                    selectedTextColor = cs.primary,
                    indicatorColor = cs.primaryContainer,
                    unselectedIconColor = cs.onSurfaceVariant,
                    unselectedTextColor = cs.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = ROUTE_DASHBOARD,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable(ROUTE_DASHBOARD) {
            DashboardScreen(
              uiState = uiState,
              onOneTapRoot = viewModel::runOneTapRootActivation,
              onRefreshTelemetry = viewModel::refreshEnvironmentAndApps,
              onRunQuickCommand = viewModel::runQuickCommand,
              onNavigateToGuide = { navigateTo(ROUTE_GUIDE) },
              onNavigateToApps = { navigateTo(ROUTE_APPS) },
            )
          }
          composable(ROUTE_APPS) {
            AppsScreen(
              uiState = uiState,
              onSearchQueryChange = viewModel::updateSearchQuery,
              onFilterChange = viewModel::updateAppFilter,
              onSavePolicy = { app, mode, log, notify ->
                viewModel.updateAppPolicy(app, mode, log, notify)
                scope.launch {
                  snackbarHostState.showSnackbar("บันทึกสิทธิ์ ${mode.labelTh} ให้ ${app.appName} แล้ว")
                }
              },
              onTestAppWithSu = { app ->
                viewModel.testAppUidWithSu(app)
                scope.launch {
                  snackbarHostState.showSnackbar("ส่งคำสั่งตรวจสอบ ${app.packageName} ลงในบันทึกแล้ว")
                }
              },
            )
          }
          composable(ROUTE_GUIDE) {
            GuideScreen(
              uiState = uiState,
              onSelectMethod = viewModel::selectGuideMethod,
              onToggleStep = viewModel::toggleGuideStep,
              onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }
          composable(ROUTE_LOGS) {
            LogsScreen(
              uiState = uiState,
              onFilterChange = viewModel::updateLogFilter,
              onClearLogs = viewModel::clearLogs,
            )
          }
        }
      }
    }
  }
}
