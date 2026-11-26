package technology.mika.goruldu.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import technology.mika.goruldu.R
import technology.mika.goruldu.ui.components.Brand
import technology.mika.goruldu.ui.components.LoadingPanel
import technology.mika.goruldu.ui.components.SystemBarIcons
import technology.mika.goruldu.ui.home.HomeScreen
import technology.mika.goruldu.ui.importchat.ImportScreen
import technology.mika.goruldu.ui.paywall.PaywallScreen
import technology.mika.goruldu.ui.share.ShareScreen
import technology.mika.goruldu.ui.story.StoryScreen
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.welcome.WelcomeScreen

private const val FADE_MILLIS = 180

@Composable
fun GorulduApp(viewModel: MainViewModel) {
    val start by viewModel.start.collectAsStateWithLifecycle()
    when (val current = start) {
        StartState.Loading -> StartLoadingScreen()
        is StartState.Ready -> {
            val navController = rememberNavController()
            val pendingImport by viewModel.pendingImport.collectAsStateWithLifecycle()
            LaunchedEffect(pendingImport) {
                val source = pendingImport ?: return@LaunchedEffect
                navController.navigate(Routes.import(source)) { launchSingleTop = false }
                viewModel.onPendingImportOpened()
            }
            GorulduNavHost(navController, startOnHome = current.hasReports)
        }
    }
}

@Composable
private fun StartLoadingScreen() {
    SystemBarIcons(darkIcons = false)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GorulduColors.Ink),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Brand()
        Spacer(Modifier.height(24.dp))
        LoadingPanel(stringResource(R.string.start_loading), GorulduColors.Muted)
    }
}

@Composable
private fun GorulduNavHost(navController: NavHostController, startOnHome: Boolean) {
    NavHost(
        navController = navController,
        startDestination = if (startOnHome) Routes.HOME else Routes.WELCOME,
        modifier = Modifier
            .fillMaxSize()
            .background(GorulduColors.Ink),
        enterTransition = { fadeIn(tween(FADE_MILLIS)) },
        exitTransition = { fadeOut(tween(FADE_MILLIS)) },
        popEnterTransition = { fadeIn(tween(FADE_MILLIS)) },
        popExitTransition = { fadeOut(tween(FADE_MILLIS)) },
    ) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onUpload = { navController.navigate(Routes.import()) },
                onOpenReports = { navController.goHome() },
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                viewModel = hiltViewModel(),
                onImport = { navController.navigate(Routes.import()) },
                onOpenReport = { reportId -> navController.navigate(Routes.story(reportId)) },
            )
        }
        composable(
            route = Routes.IMPORT,
            arguments = listOf(
                navArgument(Routes.ARG_SOURCE) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            ImportScreen(
                viewModel = hiltViewModel(),
                onBack = { if (!navController.popBackStack()) navController.goHome() },
                onReportReady = { reportId ->
                    navController.goHome()
                    navController.navigate(Routes.story(reportId))
                },
            )
        }
        composable(
            route = Routes.STORY,
            arguments = listOf(navArgument(Routes.ARG_REPORT_ID) { type = NavType.StringType }),
        ) {
            StoryScreen(
                viewModel = hiltViewModel(),
                onClose = { navController.goHome() },
                onShare = { reportId, card -> navController.navigate(Routes.share(reportId, card)) },
                onPaywall = { navController.navigate(Routes.PAYWALL) },
            )
        }
        composable(Routes.PAYWALL) {
            PaywallScreen(
                viewModel = hiltViewModel(),
                onClose = { navController.popBackStack() },
            )
        }
        composable(
            route = Routes.SHARE,
            arguments = listOf(
                navArgument(Routes.ARG_REPORT_ID) { type = NavType.StringType },
                navArgument(Routes.ARG_CARD) { type = NavType.StringType },
            ),
        ) {
            ShareScreen(
                viewModel = hiltViewModel(),
                onBack = { navController.popBackStack() },
                onOpenReports = { navController.goHome() },
            )
        }
    }
}

/** Makes Home the only screen on the back stack, reusing it when it is already there. */
private fun NavHostController.goHome() {
    if (popBackStack(Routes.HOME, inclusive = false)) return
    navigate(Routes.HOME) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
